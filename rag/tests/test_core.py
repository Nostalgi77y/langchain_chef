from __future__ import annotations

from pathlib import Path
from types import SimpleNamespace

import pytest
from pypdf import PdfWriter

from file_history_store import FileHistoryStore
from knowledge_base import KnowledgeBaseService
from rag import RagService


class FakeVectorStore:
    def __init__(self):
        self.documents = []
        self.ids = []

    def has_file(self, file_hash):
        return any(d.metadata["file_hash"] == file_hash for d in self.documents)

    def add_documents(self, documents, ids):
        self.documents.extend(documents)
        self.ids.extend(ids)

    def delete_by_file_name(self, file_name):
        old = len(self.documents)
        self.documents = [d for d in self.documents if d.metadata["file_name"] != file_name]
        return old - len(self.documents)

    def delete_document(self, file_hash):
        old = len(self.documents)
        self.documents = [d for d in self.documents if d.metadata["file_hash"] != file_hash]
        return old - len(self.documents)

    def similarity_search(self, query, top_k=None):
        return [{"content": "鸡肉必须充分加热。", "metadata": {"file_name": "安全.txt", "chunk_id": "c1", "file_type": "txt"}, "score": 0.91}]


@pytest.fixture
def settings(tmp_path):
    data = tmp_path / "data"
    data.mkdir()
    return SimpleNamespace(data_path=data, chat_history_path=tmp_path / "history", chunk_size=20,
                           chunk_overlap=5, top_k=5, relevance_threshold=0.25, api_key="",
                           llm_model="unused", base_url="", temperature=0.1)


def test_txt_ingest_chinese_and_duplicate(tmp_path, settings):
    source = tmp_path / "食品安全.txt"
    source.write_text("鸡肉需要充分加热。生熟砧板应分开，避免交叉污染。", encoding="utf-8")
    store = FakeVectorStore()
    kb = KnowledgeBaseService(store, settings)
    first = kb.ingest_file(source)
    second = kb.ingest_file(source)
    assert first["chunk_count"] > 0
    assert second["duplicate"] is True
    assert all(d.metadata["file_name"] == source.name for d in store.documents)


def test_empty_file_rejected(tmp_path, settings):
    source = tmp_path / "empty.txt"
    source.write_bytes(b"")
    with pytest.raises(ValueError, match="文件为空"):
        KnowledgeBaseService(FakeVectorStore(), settings).ingest_file(source)


def test_pdf_without_text_rejected(tmp_path, settings):
    source = tmp_path / "scan.pdf"
    writer = PdfWriter()
    writer.add_blank_page(width=100, height=100)
    with source.open("wb") as output:
        writer.write(output)
    with pytest.raises(ValueError, match="OCR"):
        KnowledgeBaseService(FakeVectorStore(), settings).ingest_file(source)


def test_history_isolated_and_safe(tmp_path):
    history = FileHistoryStore(tmp_path)
    history.add_message("user-a", "user", "番茄怎么保存")
    history.add_message("user-b", "user", "鸡蛋怎么保存")
    assert history.get_history("user-a")[0]["content"] == "番茄怎么保存"
    assert history.get_history("user-b")[0]["content"] == "鸡蛋怎么保存"
    history.add_message("../../escape", "assistant", "安全")
    assert all(path.parent == tmp_path for path in tmp_path.glob("*.json"))


def test_retrieve_and_no_relevant(settings, tmp_path):
    service = RagService(FakeVectorStore(), settings, FileHistoryStore(tmp_path))
    result = service.retrieve("鸡肉安全吗")
    assert result["documents"][0]["file_name"] == "安全.txt"
    service.vector_store.similarity_search = lambda *_args, **_kwargs: []
    empty = service.retrieve("不存在的知识")
    assert empty["documents"] == []
    assert "没有检索到" in empty["message"]
