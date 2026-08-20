"""RAG 检索与独立问答核心；不依赖 Streamlit/FastAPI。"""
from __future__ import annotations

from functools import lru_cache
from typing import Any

from langchain_openai import ChatOpenAI

from config_data import Settings, get_settings
from file_history_store import FileHistoryStore
from vector_stores import VectorStoreService, get_vector_store

SYSTEM_PROMPT = """你是 AI 私厨的专业知识检索与回答模块。优先依据 Knowledge Context，以简体中文回答。
不得编造 Context 中不存在的事实；信息不足时明确说“知识库信息不足”。不要强行使用不相关内容。
涉及发霉、腐败、异味、过期、交叉污染、未充分加热或其他食品安全风险时采取保守策略，不能把明显变质食品描述为安全。
尽可能在回答中标注来源文件。"""


class RagService:
    def __init__(self, vector_store: VectorStoreService | None = None, settings: Settings | None = None, history: FileHistoryStore | None = None) -> None:
        self.settings = settings or get_settings()
        self.vector_store = vector_store or get_vector_store()
        self.history = history or FileHistoryStore()
        self._llm: ChatOpenAI | None = None

    def retrieve(self, query: str, top_k: int | None = None) -> dict[str, Any]:
        clean_query = " ".join(query.split())
        if not clean_query:
            return {"success": False, "query": query, "documents": [], "message": "query 不能为空"}
        results = self.vector_store.similarity_search(clean_query, top_k)
        documents = []
        for item in results:
            score = item["score"]
            if score < self.settings.relevance_threshold:
                continue
            meta = item["metadata"]
            documents.append({
                "file_name": meta.get("file_name", ""), "chunk_id": meta.get("chunk_id", ""),
                "file_type": meta.get("file_type", ""), "content": item["content"], "score": round(score, 6),
            })
        message = "检索成功" if documents else "没有检索到足够相关的知识"
        return {"success": True, "query": clean_query, "documents": documents, "message": message}

    def ask(self, query: str, session_id: str) -> dict[str, Any]:
        retrieval = self.retrieve(query)
        sources = retrieval["documents"]
        if not sources:
            return {"success": True, "answer": "没有检索到足够相关的知识。建议由 AI 私厨使用网络搜索或通用知识继续处理。", "sources": [], "message": retrieval["message"]}
        if not self.settings.api_key:
            raise RuntimeError("DASHSCOPE_API_KEY 未配置")
        if self._llm is None:
            self._llm = ChatOpenAI(model=self.settings.llm_model, api_key=self.settings.api_key, base_url=self.settings.base_url, temperature=self.settings.temperature)
        context = "\n\n".join(f"[来源：{s['file_name']} / {s['chunk_id']}]\n{s['content']}" for s in sources)
        history = self.history.get_history(session_id)[-6:]
        history_text = "\n".join(f"{m['role']}: {m['content']}" for m in history)
        prompt = f"{SYSTEM_PROMPT}\n\n最近对话：\n{history_text or '无'}\n\nKnowledge Context：\n{context}\n\n用户问题：{query}"
        answer = str(self._llm.invoke(prompt).content)
        self.history.add_message(session_id, "user", query)
        self.history.add_message(session_id, "assistant", answer)
        return {"success": True, "answer": answer, "sources": sources, "message": "回答成功"}


@lru_cache(maxsize=1)
def get_rag_service() -> RagService:
    return RagService()
