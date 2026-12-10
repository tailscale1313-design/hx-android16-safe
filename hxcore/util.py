"""Shared configuration, networking, and extension points for safe HX."""
from __future__ import annotations

import json
import socket
import urllib.error
import urllib.request
from dataclasses import asdict, is_dataclass
from pathlib import Path
from typing import Any

CFG: dict[str, Any] = {
    "safe": True,
    "authorized": False,
    "exploit": False,
    "threads": 8,
    "timeout": 5.0,
    "out": ".",
}

# Deliberate extension points: connectors and skills can register non-destructive
# checks here without changing the core dispatcher.
CONNECTORS: dict[str, Any] = {}
SKILLS: dict[str, Any] = {}


def register_connector(name: str, connector: Any) -> None:
    """Register an optional connector adapter by name."""
    CONNECTORS[name] = connector


def register_skill(name: str, skill: Any) -> None:
    """Register an optional safe assessment skill by name."""
    SKILLS[name] = skill


def fetch(url: str, *, timeout: float | None = None, method: str = "GET") -> tuple[int, dict[str, str], bytes]:
    """Fetch at most 64 KiB, never follow credentials or submit a form."""
    req = urllib.request.Request(url, method=method, headers={"User-Agent": "HX-safe/1.0"})
    try:
        with urllib.request.urlopen(req, timeout=timeout or CFG["timeout"]) as resp:
            return resp.status, dict(resp.headers.items()), resp.read(65536)
    except urllib.error.HTTPError as exc:
        return exc.code, dict(exc.headers.items()), exc.read(65536)


def tcp_probe(host: str, port: int, timeout: float | None = None) -> bool:
    """Check TCP reachability only; do not authenticate or send service commands."""
    try:
        with socket.create_connection((host, port), timeout=timeout or CFG["timeout"]):
            return True
    except (OSError, TimeoutError):
        return False


def jsonable(value: Any) -> Any:
    if is_dataclass(value):
        return asdict(value)
    if isinstance(value, Path):
        return str(value)
    return value


def write_json(path: str | Path, data: Any) -> None:
    Path(path).write_text(json.dumps(data, indent=2, default=jsonable), encoding="utf-8")
