"""AI 私厨 RAG 的集中配置。所有密钥只从环境变量读取。"""
from __future__ import annotations

import os
from dataclasses import dataclass
from functools import lru_cache
from pathlib import Path

from dotenv import load_dotenv

RAG_DIR = Path(__file__).resolve().parent
PROJECT_DIR = RAG_DIR.parent
load_dotenv(PROJECT_DIR / ".env")
load_dotenv(RAG_DIR / ".env", override=True)


@dataclass(frozen=True)
class Settings:
    rag_dir: Path = RAG_DIR
    chroma_path: Path = RAG_DIR / "chroma_db"
    data_path: Path = RAG_DIR / "data"
    chat_history_path: Path = RAG_DIR / "chat_history"
    collection_name: str = os.getenv("RAG_COLLECTION_NAME", "ai_private_chef")
    chunk_size: int = int(os.getenv("RAG_CHUNK_SIZE", "800"))
    chunk_overlap: int = int(os.getenv("RAG_CHUNK_OVERLAP", "120"))
    top_k: int = int(os.getenv("RAG_TOP_K", "5"))
    relevance_threshold: float = float(os.getenv("RAG_RELEVANCE_THRESHOLD", "0.25"))
    temperature: float = float(os.getenv("RAG_TEMPERATURE", "0.1"))
    api_key: str = os.getenv("DASHSCOPE_API_KEY", "")
    base_url: str = os.getenv("DASHSCOPE_BASE_URL", "https://dashscope.aliyuncs.com/compatible-mode/v1")
    llm_model: str = os.getenv("RAG_LLM_MODEL", os.getenv("CHEF_MODEL_NAME", "qwen-plus"))
    embedding_model: str = os.getenv("RAG_EMBEDDING_MODEL", "text-embedding-v4")
    embedding_batch_size: int = min(int(os.getenv("RAG_EMBEDDING_BATCH_SIZE", "10")), 10)

    def ensure_directories(self) -> None:
        for path in (self.chroma_path, self.data_path, self.chat_history_path):
            path.mkdir(parents=True, exist_ok=True)


@lru_cache(maxsize=1)
def get_settings() -> Settings:
    settings = Settings()
    settings.ensure_directories()
    return settings
