"""知识文件读取、清洗、切分和入库。"""
from __future__ import annotations

import hashlib
import re
import shutil
from pathlib import Path
from typing import Any

from langchain_core.documents import Document
from langchain_text_splitters import RecursiveCharacterTextSplitter
from pypdf import PdfReader

from config_data import Settings, get_settings
from vector_stores import VectorStoreService, get_vector_store


class KnowledgeBaseService:
    SUPPORTED = {".txt", ".md", ".pdf"}

    def __init__(self, vector_store: VectorStoreService | None = None, settings: Settings | None = None) -> None:
        self.settings = settings or get_settings()
        self.vector_store = vector_store or get_vector_store()
        self.splitter = RecursiveCharacterTextSplitter(
            chunk_size=self.settings.chunk_size,
            chunk_overlap=self.settings.chunk_overlap,
            separators=["\n\n", "\n", "。", "！", "？", ";", "；", "，", " ", ""],
        )

    def ingest_file(self, source: str | Path, replace: bool = False) -> dict[str, Any]:
        path = Path(source)
        if not path.is_file():
            raise FileNotFoundError(f"文件不存在：{path}")
        suffix = path.suffix.lower()
        if suffix not in self.SUPPORTED:
            raise ValueError(f"不支持的文件类型：{suffix}")
        raw = path.read_bytes()
        if not raw:
            raise ValueError("文件为空")
        file_hash = hashlib.sha256(raw).hexdigest()
        if self.vector_store.has_file(file_hash) and not replace:
            return {"success": True, "duplicate": True, "file_name": path.name, "file_hash": file_hash, "chunk_count": 0, "message": "相同文件已存在，已跳过"}
        text = self._read(path)
        text = re.sub(r"[ \t]+", " ", re.sub(r"\r\n?", "\n", text)).strip()
        if not text:
            raise ValueError("未读取到有效文本；扫描版 PDF 请先进行 OCR")
        if replace:
            self.vector_store.delete_by_file_name(path.name)
        chunks = [chunk.strip() for chunk in self.splitter.split_text(text) if chunk.strip()]
        documents, ids = [], []
        for index, chunk in enumerate(chunks):
            chunk_id = f"{file_hash[:16]}-{index:05d}"
            documents.append(Document(page_content=chunk, metadata={
                "source": path.name, "file_name": path.name, "chunk_id": chunk_id,
                "file_type": suffix.lstrip("."), "file_hash": file_hash,
            }))
            ids.append(chunk_id)
        self.vector_store.add_documents(documents, ids)
        stored = self.settings.data_path / path.name
        if path.resolve() != stored.resolve():
            shutil.copy2(path, stored)
        return {"success": True, "duplicate": False, "file_name": path.name, "file_hash": file_hash, "chunk_count": len(chunks), "message": "知识库更新成功"}

    def delete_file(self, file_hash: str, file_name: str = "") -> int:
        deleted = self.vector_store.delete_document(file_hash)
        if file_name:
            stored = self.settings.data_path / Path(file_name).name
            if stored.exists():
                stored.unlink()
        return deleted

    def _read(self, path: Path) -> str:
        if path.suffix.lower() == ".pdf":
            reader = PdfReader(str(path))
            return "\n\n".join(page.extract_text() or "" for page in reader.pages)
        raw = path.read_bytes()
        for encoding in ("utf-8-sig", "utf-8", "gb18030"):
            try:
                return raw.decode(encoding)
            except UnicodeDecodeError:
                continue
        raise ValueError("无法识别文本编码，请转换为 UTF-8")
