"""Recommendation microservice — phase 2 ML insights.

This is a thin FastAPI service the Java backend can call to enrich
funnel/session insights with statistical models. Today it returns
rule-based suggestions; replace with sklearn / XGBoost / LightGBM later.
"""
from typing import List, Optional

from fastapi import FastAPI
from pydantic import BaseModel

app = FastAPI(title="Event Analytics — Recommendations", version="0.1.0")


class FunnelStep(BaseModel):
    index: int
    eventName: str
    users: int
    conversionFromPrev: float
    conversionFromStart: float
    dropOffRate: float
    avgMinutesFromPrev: Optional[float] = None


class FunnelInsightRequest(BaseModel):
    steps: List[FunnelStep]
    overallConversion: float


class InsightResponse(BaseModel):
    insights: List[str]
    score: float  # 0..1 overall funnel health


@app.get("/health")
def health():
    return {"status": "ok"}


@app.post("/insights/funnel", response_model=InsightResponse)
def funnel_insights(req: FunnelInsightRequest) -> InsightResponse:
    insights: List[str] = []
    worst = max((s for s in req.steps if s.index > 0),
                key=lambda s: s.dropOffRate, default=None)
    if worst and worst.dropOffRate > 0.5:
        insights.append(
            f"Step {worst.index + 1} ({worst.eventName}) loses "
            f"{worst.dropOffRate * 100:.0f}% of users — biggest leak."
        )
    if req.overallConversion < 0.1:
        insights.append(
            f"Overall conversion is low ({req.overallConversion * 100:.1f}%); "
            "consider shortening the funnel or A/B testing the entry step."
        )
    slow = [s for s in req.steps if s.avgMinutesFromPrev and s.avgMinutesFromPrev > 60]
    for s in slow:
        insights.append(
            f"Step {s.index + 1} ({s.eventName}) takes ~{s.avgMinutesFromPrev:.0f} min — "
            "users may be abandoning the session."
        )
    if not insights:
        insights.append("Funnel performance looks healthy.")

    score = max(0.0, min(1.0, req.overallConversion))
    return InsightResponse(insights=insights, score=score)
