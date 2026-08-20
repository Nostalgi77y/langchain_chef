"""ChromaDB 持久化向量服务。"""
from __future__ import annotations

from functools import lru_cache
from typing import Any, Iterable

from langchain_chroma import Chroma
from langchain_core.documents import Document
from langchain_openai import OpenAIEmbeddings

from config_data import Settings, get_settings


class VectorStoreService:
    def __init__(self, settings: Settings | None = None) -> None:
        self.settings = settings or get_settings()
        if not self.settings.api_key:
            raise RuntimeError("DASHSCOPE_API_KEY 未配置，无法生成 Embedding")
        self.embeddings = OpenAIEmbeddings(
            model=self.settings.embedding_model,
            api_key=self.settings.api_key,
            base_url=self.settings.base_url,
            check_embedding_ctx_length=False,
            # DashScope Embedding API 要求 input.contents 每批不得超过 10 条。
            chunk_size=self.settings.embedding_batch_size,
        )
        self.store = Chroma(
            collection_name=self.settings.collection_name,
            embedding_function=self.embeddings,
            persist_directory=str(self.settings.chroma_path),
            collection_metadata={"hnsw:space": "cosine"},
        )

    @property
    def collection(self):
        return self.store._collection

    def add_documents(self, documents: list[Document], ids: list[str]) -> None:
        if documents:
            self.store.add_documents(documents=documents, ids=ids)

    def similarity_search(self, query: str, top_k: int | None = None) -> list[dict[str, Any]]:
        if not query.strip() or self.collection.count() == 0:
            return []
        results = self.store.similarity_search_with_relevance_scores(
            query.strip(), k=top_k or self.settings.top_k
        )
        return [
            {"content": doc.page_content, "metadata": dict(doc.metadata), "score": float(score)}
            for doc, score in results
        ]

    def delete_document(self, file_hash: str) -> int:
        found = self.collection.get(where={"file_hash": file_hash}, include=[])
        ids = found.get("ids", [])
        if ids:
            self.collection.delete(ids=ids)
        return len(ids)

    def delete_by_file_name(self, file_name: str) -> int:
        found = self.collection.get(where={"file_name": file_name}, include=[])
        ids = found.get("ids", [])
        if ids:
            self.collection.delete(ids=ids)
        return len(ids)

    def has_file(self, file_hash: str) -> bool:
        return bool(self.collection.get(where={"file_hash": file_hash}, limit=1, include=[]).get("ids"))

    def clear(self) -> int:
        count = self.collection.count()
        if count:
            all_ids = self.collection.get(include=[]).get("ids", [])
            self.collection.delete(ids=all_ids)
        return count

    def status(self) -> dict[str, Any]:
        rows = self.collection.get(include=["metadatas"])
        files: dict[str, dict[str, Any]] = {}
        for metadata in rows.get("metadatas") or []:
            if not metadata:
                continue
            key = str(metadata.get("file_hash", metadata.get("file_name", "unknown")))
            item = files.setdefault(key, {
                "file_hash": metadata.get("file_hash", ""),
                "file_name": metadata.get("file_name", ""),
                "file_type": metadata.get("file_type", ""),
                "chunk_count": 0,
            })
            item["chunk_count"] += 1
        return {"collection": self.settings.collection_name, "chunk_count": self.collection.count(), "files": list(files.values())}


@lru_cache(maxsize=1)
def get_vector_store() -> VectorStoreService:
    return VectorStoreService()
