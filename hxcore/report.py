"""Findings and deterministic safe-assessment reports."""
from __future__ import annotations

from dataclasses import asdict, dataclass, field

WEIGHTS = {"info": 0, "low": 1, "medium": 3, "high": 7, "critical": 12}


@dataclass
class Finding:
    title: str
    severity: str
    detail: str
    target: str
    exploit: str = ""
    effort: int = 3
    evidence: str = ""
    remediation: str = ""

    @property
    def score(self) -> int:
        return WEIGHTS.get(self.severity.lower(), 0) * 2 - self.effort


@dataclass
class Report:
    target: str
    kind: str
    intent: str = ""
    findings: list[Finding] = field(default_factory=list)
    errors: list[str] = field(default_factory=list)
    posture: str = "PASSIVE"

    def add(self, finding: Finding) -> None:
        self.findings.append(finding)

    def add_error(self, message: str) -> None:
        self.errors.append(message)

    def ranked(self, limit: int = 3) -> list[Finding]:
        return sorted(self.findings, key=lambda f: (f.score, f.severity), reverse=True)[:limit]

    def to_dict(self) -> dict:
        return {
            "target": self.target,
            "kind": self.kind,
            "intent": self.intent,
            "posture": self.posture,
            "findings": [asdict(f) | {"score": f.score} for f in self.findings],
            "attack_paths": [
                {"rank": i, "title": f.title, "score": f.score,
                 "why_first": "Highest risk-to-effort remediation path."}
                for i, f in enumerate(self.ranked(), 1)
            ],
            "errors": self.errors,
        }
