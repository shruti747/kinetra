from __future__ import annotations

import hashlib
import json
import threading
import time
from datetime import datetime, timezone

from app.local_ml_engine import LocalFitnessIntelligence
from app.schemas import (
    AnalyzedDataSummary,
    FitnessAnalysisRequest,
    FitnessAnalysisResponse,
)


def _percent_change(current: float, previous: float) -> float | None:
    if previous <= 0.0:
        return None
    return round(((current - previous) / previous) * 100.0, 1)


def _classify_consistency(active_days: int, weekly_count: int) -> str:
    if weekly_count == 0 and active_days == 0:
        return "No recent sessions"
    if active_days >= 4 or weekly_count >= 4:
        return "Consistent"
    if active_days >= 2 or weekly_count >= 2:
        return "Moderate"
    return "Light / Sporadic"


def _classify_sufficiency(req: FitnessAnalysisRequest) -> str:
    total_recent = len(req.recent_activities)
    monthly_count = req.monthly.activities_count
    if monthly_count == 0 and total_recent == 0:
        return "insufficient"
    if monthly_count < 3 and total_recent < 3:
        return "limited"
    return "sufficient"


def _sanitize_list(items: list[str], limit: int = 5) -> list[str]:
    cleaned: list[str] = []
    for raw in items:
        s = " ".join(str(raw).split()).strip()
        if s and s not in cleaned:
            cleaned.append(s[:300])
        if len(cleaned) >= limit:
            break
    return cleaned


class FitnessAnalysisEngine:
    """
    100% local Python statistical + Scikit-learn fitness analysis engine
    with per-user TTL caching. Zero external AI API calls.
    """

    def __init__(
        self,
        local_intelligence: LocalFitnessIntelligence | None = None,
        cache_ttl_minutes: int = 360,
    ) -> None:
        self._intelligence = local_intelligence or LocalFitnessIntelligence()
        self._cache_ttl_seconds = max(60, cache_ttl_minutes * 60)
        self._cache_lock = threading.Lock()
        self._cache: dict[str, tuple[float, FitnessAnalysisResponse]] = {}
        self._latest_by_user: dict[int, FitnessAnalysisResponse] = {}

    def _compute_summary(self, req: FitnessAnalysisRequest) -> AnalyzedDataSummary:
        weekly_delta = _percent_change(req.weekly.total_distance_km, req.weekly.previous_week_distance_km)
        monthly_delta = _percent_change(req.monthly.total_distance_km, req.monthly.previous_month_distance_km)
        consistency = _classify_consistency(req.weekly.active_days_count, req.weekly.activities_count)
        sufficiency = _classify_sufficiency(req)

        return AnalyzedDataSummary(
            total_weekly_km=round(req.weekly.total_distance_km, 2),
            previous_weekly_km=round(req.weekly.previous_week_distance_km, 2),
            weekly_change_percent=weekly_delta,
            weekly_activities_count=req.weekly.activities_count,
            total_monthly_km=round(req.monthly.total_distance_km, 2),
            previous_monthly_km=round(req.monthly.previous_month_distance_km, 2),
            monthly_change_percent=monthly_delta,
            monthly_activities_count=req.monthly.activities_count,
            consistency_label=consistency,
            data_sufficiency=sufficiency,
        )

    def _build_cache_key(self, req: FitnessAnalysisRequest) -> str:
        payload = req.model_dump(exclude={"force_refresh"})
        digest = hashlib.sha256(
            json.dumps(payload, sort_keys=True, separators=(",", ":")).encode("utf-8")
        ).hexdigest()
        return f"u{req.user_id}:{req.analysis_type}:{digest}"

    def analyze(self, req: FitnessAnalysisRequest) -> FitnessAnalysisResponse:
        cache_key = self._build_cache_key(req)
        now_monotonic = time.monotonic()

        if not req.force_refresh:
            with self._cache_lock:
                hit = self._cache.get(cache_key)
                if hit and (now_monotonic - hit[0]) < self._cache_ttl_seconds:
                    cached_resp = hit[1].model_copy(update={"cached": True})
                    self._latest_by_user[req.user_id] = cached_resp
                    return cached_resp

        summary = self._compute_summary(req)
        output = self._intelligence.analyze(req, summary)

        limitations = _sanitize_list(output.data_limitations)
        if summary.data_sufficiency == "insufficient" and not any(
            "insufficient" in item.lower() or "no " in item.lower() for item in limitations
        ):
            limitations.insert(
                0,
                "Insufficient completed activity history to establish multi-week performance trends.",
            )

        response = FitnessAnalysisResponse(
            analysis_type=req.analysis_type,
            analysis_period=req.analysis_period,
            data_sufficiency=summary.data_sufficiency,
            analyzed_data_summary=summary,
            weekly_analysis=output.weekly_analysis.strip(),
            monthly_analysis=output.monthly_analysis.strip(),
            performance_improvements=_sanitize_list(output.performance_improvements),
            areas_to_improve=_sanitize_list(output.areas_to_improve),
            personalized_recommendations=_sanitize_list(output.personalized_recommendations),
            heart_rate_insights=output.heart_rate_insights.strip(),
            suggested_goals=output.suggested_goals,
            data_limitations=limitations,
            model_used=output.model_used,
            generated_at=datetime.now(timezone.utc).isoformat(),
            cached=False,
        )

        with self._cache_lock:
            self._cache[cache_key] = (now_monotonic, response)
            self._latest_by_user[req.user_id] = response

        return response

    def get_latest_for_user(self, user_id: int) -> FitnessAnalysisResponse | None:
        with self._cache_lock:
            return self._latest_by_user.get(user_id)
