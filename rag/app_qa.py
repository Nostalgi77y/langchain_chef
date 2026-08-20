"""Streamlit RAG 独立验证页面。"""
from __future__ import annotations

import uuid

import streamlit as st

from rag import get_rag_service

st.set_page_config(page_title="AI 私厨 RAG", page_icon="👨‍🍳", layout="wide")
st.title("AI 私厨 RAG")


@st.cache_resource
def service():
    return get_rag_service()


if "session_id" not in st.session_state:
    st.session_state.session_id = str(uuid.uuid4())
try:
    rag = service()
except Exception as exc:
    st.error(f"RAG 初始化失败：{exc}")
    st.stop()

with st.sidebar:
    st.caption(f"会话：{st.session_state.session_id}")
    if st.button("新建会话"):
        st.session_state.session_id = str(uuid.uuid4())
        st.rerun()
    if st.button("清空会话"):
        rag.history.clear_session(st.session_state.session_id)
        st.rerun()

for message in rag.history.get_history(st.session_state.session_id):
    with st.chat_message(message["role"]):
        st.write(message["content"])

query = st.chat_input("询问食品、营养、烹饪或菜谱知识")
if query:
    with st.chat_message("user"):
        st.write(query)
    try:
        with st.spinner("正在检索知识库…"):
            result = rag.ask(query, st.session_state.session_id)
        with st.chat_message("assistant"):
            st.write(result["answer"])
            with st.expander(f"Sources（{len(result['sources'])}）", expanded=True):
                if not result["sources"]:
                    st.info(result.get("message", "没有检索到足够相关的知识"))
                for source in result["sources"]:
                    st.markdown(f"**{source['file_name']} · {source['chunk_id']} · score={source['score']:.3f}**")
                    st.write(source["content"])
    except Exception as exc:
        st.error(f"问答失败：{exc}")
