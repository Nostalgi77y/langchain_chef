"""供 Spring Boot 调用的 FastAPI 接口。"""
from __future__ import annotations

import logging
from typing import Any

from fastapi import FastAPI, HTTPException
from pydantic import BaseModel, Field

from config_data import get_settings
from rag import get_rag_service
from vector_stores import get_vector_store

logging.basicConfig(level=logging.INFO)
logger = logging.getLogger(__name__)
app = FastAPI(title="AI 私厨 RAG API", version="1.0.0")


class RetrieveRequest(BaseModel):
    query: str = Field(min_length=1, max_length=4000)
    top_k: int | None = Field(default=None, ge=1, le=20)


class AskRequest(BaseModel):
    query: str = Field(min_length=1, max_length=4000)
    session_id: str = Field(min_length=1, max_length=100)


@app.get("/health")
def health() -> dict[str, Any]:
    settings = get_settings()
    result: dict[str, Any] = {"status": "ok", "api_key_configured": bool(settings.api_key)}
    try:
        result.update(get_vector_store().status())
    except Exception as exc:
        result.update({"status": "degraded", "message": str(exc)})
    return result


@app.post("/retrieve")
def retrieve(request: RetrieveRequest) -> dict[str, Any]:
    try:
        return get_rag_service().retrieve(request.query, request.top_k)
    except Exception as exc:
        logger.exception("RAG 检索失败")
        raise HTTPException(status_code=503, detail=f"RAG 检索暂时不可用：{exc}") from exc


@app.post("/ask")
def ask(request: AskRequest) -> dict[str, Any]:
    try:
        return get_rag_service().ask(request.query, request.session_id)
    except Exception as exc:
        logger.exception("RAG 问答失败")
        raise HTTPException(status_code=503, detail=f"RAG 问答暂时不可用：{exc}") from exc
