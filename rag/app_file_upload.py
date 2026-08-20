"""Streamlit 知识库管理页面。"""
from __future__ import annotations

import tempfile
from pathlib import Path

import streamlit as st

from knowledge_base import KnowledgeBaseService
from vector_stores import get_vector_store

st.set_page_config(page_title="AI 私厨 - RAG 知识库管理", page_icon="📚", layout="wide")
st.title("AI 私厨 - RAG 知识库管理")


@st.cache_resource
def services() -> tuple[KnowledgeBaseService, object]:
    store = get_vector_store()
    return KnowledgeBaseService(vector_store=store), store


try:
    kb, vector_store = services()
except Exception as exc:
    st.error(f"RAG 初始化失败：{exc}")
    st.stop()

uploads = st.file_uploader("上传食品、营养或菜谱知识", type=["txt", "md", "pdf"], accept_multiple_files=True)
replace = st.checkbox("同名文件视为更新（删除旧版本后写入）", value=True)
if uploads:
    for uploaded in uploads:
        st.write(f"**{uploaded.name}** · {uploaded.type or '未知类型'} · {uploaded.size / 1024:.1f} KB")
if st.button("上传 / 更新知识库", type="primary", disabled=not uploads):
    for uploaded in uploads or []:
        suffix = Path(uploaded.name).suffix
        temp_path: Path | None = None
        try:
            with tempfile.NamedTemporaryFile(delete=False, suffix=suffix) as temp:
                temp.write(uploaded.getvalue())
                temp_path = Path(temp.name)
            # 临时文件名不应成为知识来源，复制到安全的原始文件名后再入库。
            target = kb.settings.data_path / Path(uploaded.name).name
            target.write_bytes(temp_path.read_bytes())
            result = kb.ingest_file(target, replace=replace)
            st.success(f"{uploaded.name}：{result['message']}，新增 {result['chunk_count']} 个 chunk")
        except Exception as exc:
            st.error(f"{uploaded.name}：{exc}")
        finally:
            if temp_path and temp_path.exists():
                temp_path.unlink()

st.divider()
status = vector_store.status()
left, right = st.columns(2)
left.metric("知识文件", len(status["files"]))
right.metric("Chunk 数量", status["chunk_count"])
st.subheader("当前知识文件")
if not status["files"]:
    st.info("知识库为空")
for item in status["files"]:
    c1, c2, c3, c4 = st.columns([4, 1, 1, 1])
    c1.write(item["file_name"])
    c2.write(item["file_type"].upper())
    c3.write(f"{item['chunk_count']} chunks")
    if c4.button("删除", key=f"delete-{item['file_hash']}"):
        deleted = kb.delete_file(item["file_hash"], item["file_name"])
        st.success(f"已删除 {deleted} 个 chunk")
        st.rerun()

if st.button("清空知识库"):
    st.session_state["confirm_clear"] = True
if st.session_state.get("confirm_clear"):
    st.warning("此操作会删除所有向量，但不会删除 data 中的原始文件。")
    if st.button("确认清空", type="primary"):
        count = vector_store.clear()
        st.session_state["confirm_clear"] = False
        st.success(f"已清空 {count} 个 chunk")
        st.rerun()
