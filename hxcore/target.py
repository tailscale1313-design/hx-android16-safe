"""Target parsing and classification."""
from __future__ import annotations

import ipaddress
import re
from dataclasses import dataclass, field
from urllib.parse import urlparse


@dataclass
class Target:
    raw: str
    kind: str
    value: str
    scheme: str = ""
    host: str = ""
    metadata: dict[str, str] = field(default_factory=dict)


def classify(raw: str) -> Target:
    value = raw.strip()
    if "@" in value and re.fullmatch(r"[^@\s]+@[^@\s]+\.[^@\s]+", value):
        return Target(raw, "email", value, metadata={"domain": value.rsplit("@", 1)[1].lower()})
    digits = re.sub(r"[^0-9+]", "", value)
    if value.startswith("+") and len(digits) >= 8:
        return Target(raw, "phone", value)
    candidate = value if "://" in value else f"http://{value}"
    parsed = urlparse(candidate)
    host = parsed.hostname or ""
    try:
        ipaddress.ip_address(host)
        kind = "ip" if "://" not in value or parsed.path in ("", "/") else "url"
    except ValueError:
        kind = "url" if "://" in value or "/" in value else "domain"
    return Target(raw, kind, value, parsed.scheme, host, {"port": str(parsed.port or "")})
