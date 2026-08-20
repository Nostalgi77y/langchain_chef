"""按 session_id 隔离的 JSON 会话历史。"""
from __future__ import annotations

import json
import re
from datetime import datetime, timezone
from pathlib import Path
from threading import RLock
from typing import Any

from config_data import get_settings


class FileHistoryStore:
    def __init__(self, directory: Path | None = None) -> None:
        self.directory = directory or get_settings().chat_history_path
        self.directory.mkdir(parents=True, exist_ok=True)
        self._lock = RLock()

    def _path(self, session_id: str) -> Path:
        safe = re.sub(r"[^A-Za-z0-9_-]", "_", session_id.strip())[:80]
        if not safe:
            raise ValueError("session_id 不能为空")
        return self.directory / f"{safe}.json"

    def create_session(self, session_id: str) -> None:
        path = self._path(session_id)
        with self._lock:
            if not path.exists():
                path.write_text("[]", encoding="utf-8")

    def add_message(self, session_id: str, role: str, content: str) -> None:
        if role not in {"user", "assistant"}:
            raise ValueError("role 只能是 user 或 assistant")
        with self._lock:
            messages = self.get_history(session_id)
            messages.append({"role": role, "content": content, "created_at": datetime.now(timezone.utc).isoformat()})
            self._path(session_id).write_text(json.dumps(messages, ensure_ascii=False, indent=2), encoding="utf-8")

    def get_history(self, session_id: str) -> list[dict[str, Any]]:
        path = self._path(session_id)
        if not path.exists():
            return []
        try:
            value = json.loads(path.read_text(encoding="utf-8"))
            return value if isinstance(value, list) else []
        except (json.JSONDecodeError, OSError):
            return []

    def clear_session(self, session_id: str) -> None:
        self._path(session_id).write_text("[]", encoding="utf-8")
