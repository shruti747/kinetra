from __future__ import annotations

import json
from fastapi.testclient import TestClient

from app.analysis_engine import FitnessAnalysisEngine
from app.config import Settings
from app.local_ml_engine import LocalFitnessIntelligence
from app.main import app, get_analysis_engine, get_app_settings
from app.security import get_settings as security_get_settings


def _test_settings() -> Settings:
    return Settings(
        app_name="KINETRA Local Python AI Test",
        app_env="test",
        engine_model="kinetra-python-ml-v1",
        internal_service_token="test-internal-secret-123",
        cache_ttl_minutes=60,
    )


def _sample_request(
    user_id: int = 7,
    force_refresh: bool = False,
    activities_count: int = 6,
) -> dict:
    recent = [
        {
            "activity_type": "running",
            "distance_km": 4.0 + i * 0.6,
            "duration_seconds": 1500 + i * 180,
            "average_pace": "5'50\"",
            "average_speed_kmh": 9.8 + i * 0.25,
            "average_heart_rate": 142 + i,
            "source": "gps_estimate",
            "device_provider": "Phone GPS & Sensors",
            "activity_date": f"2026-12-0{i + 1} 07:15:00",
        }
        for i in range(activities_count)
    ]

    return {
        "user_id": user_id,
        "analysis_type": "comprehensive",
        "analysis_period": "Last 30 days",
        "force_refresh": force_refresh,
        "weekly": {
            "total_distance_km": 18.5,
            "previous_week_distance_km": 12.0,
            "activities_count": 3,
            "previous_week_activities_count": 2,
            "total_duration_seconds": 6600,
            "active_days_count": 3,
            "average_pace_str": "5'56\"",
            "average_speed_kmh": 10.1,
            "sport_breakdown": {"walking_km": 4.5, "running_km": 14.0, "cycling_km": 0.0, "other_km": 0.0},
        },
        "monthly": {
            "total_distance_km": 64.0,
            "previous_month_distance_km": 50.0,
            "activities_count": max(activities_count, 6),
            "previous_month_activities_count": 5,
            "total_duration_seconds": 23400,
            "average_pace_str": "6'05\"",
            "average_speed_kmh": 9.8,
            "sport_breakdown": {"walking_km": 16.0, "running_km": 48.0, "cycling_km": 0.0, "other_km": 0.0},
        },
        "heart_rate": {
            "average_bpm": 144,
            "max_recorded_bpm": 171,
            "min_recorded_bpm": 98,
            "readings_count": 6,
            "sources": ["Fastrack Smart"],
            "is_historical_only": True,
        },
        "recent_activities": recent,
    }


def _make_client(settings: Settings | None = None) -> TestClient:
    cfg = settings or _test_settings()
    engine = FitnessAnalysisEngine(
        local_intelligence=LocalFitnessIntelligence(model_name=cfg.engine_model),
        cache_ttl_minutes=60,
    )
    app.dependency_overrides[get_app_settings] = lambda: cfg
    app.dependency_overrides[security_get_settings] = lambda: cfg
    app.dependency_overrides[get_analysis_engine] = lambda: engine
    return TestClient(app)


def test_1_health_endpoint_confirms_local_engine_without_external_ai() -> None:
    client = _make_client()
    resp = client.get("/health")
    assert resp.status_code == 200
    body = resp.json()
    assert body["status"] == "ok"
    assert body["engine"] == "local-python-ml"
    assert body["external_ai"] == "none"
    assert "gemini" not in json.dumps(body).lower()


def test_2_internal_authentication_rejects_missing_or_wrong_token() -> None:
    client = _make_client()
    assert client.get("/v1/models/status").status_code == 401
    assert client.get("/v1/models/status", headers={"X-Internal-Service-Token": "wrong"}).status_code == 401
    ok = client.get("/v1/models/status", headers={"X-Internal-Service-Token": "test-internal-secret-123"})
    assert ok.status_code == 200
    assert ok.json()["configured"] is True
    assert ok.json()["external_ai"] == "none"


def test_3_invalid_request_validation_returns_422() -> None:
    client = _make_client()
    resp = client.post(
        "/v1/analyze",
        headers={"X-Internal-Service-Token": "test-internal-secret-123"},
        json={"user_id": -5},
    )
    assert resp.status_code == 422


def test_4_ml_analysis_succeeds_locally_with_sufficient_history() -> None:
    client = _make_client()
    resp = client.post(
        "/v1/analyze",
        headers={"X-Internal-Service-Token": "test-internal-secret-123"},
        json=_sample_request(user_id=7, activities_count=6),
    )
    assert resp.status_code == 200
    data = resp.json()
    assert data["data_sufficiency"] == "sufficient"
    assert data["model_used"] == "kinetra-python-ml-v1"
    assert data["cached"] is False
    assert "not live real-time BPM" in data["heart_rate_insights"]
    assert any("ML linear trend" in item for item in data["performance_improvements"])


def test_5_limited_history_uses_statistical_fallback_without_ml_overfit() -> None:
    client = _make_client()
    req = _sample_request(user_id=9, activities_count=2)
    req["monthly"]["activities_count"] = 2
    resp = client.post(
        "/v1/analyze",
        headers={"X-Internal-Service-Token": "test-internal-secret-123"},
        json=req,
    )
    assert resp.status_code == 200
    data = resp.json()
    assert data["data_sufficiency"] == "limited"
    assert data["model_used"] == "kinetra-python-stats-v1"
    assert any("at least 5" in item for item in data["data_limitations"])


def test_6_insufficient_history_handles_missing_heart_rate_honestly() -> None:
    client = _make_client()
    resp = client.post(
        "/v1/analyze",
        headers={"X-Internal-Service-Token": "test-internal-secret-123"},
        json={
            "user_id": 11,
            "analysis_type": "comprehensive",
            "analysis_period": "Last 30 days",
            "weekly": {"total_distance_km": 0, "activities_count": 0},
            "monthly": {"total_distance_km": 0, "activities_count": 0},
            "heart_rate": {"readings_count": 0},
            "recent_activities": [],
        },
    )
    assert resp.status_code == 200
    data = resp.json()
    assert data["data_sufficiency"] == "insufficient"
    assert "No historical heart-rate readings" in data["heart_rate_insights"]


def test_7_per_user_cache_isolation_and_sub_endpoints() -> None:
    client = _make_client()
    headers = {"X-Internal-Service-Token": "test-internal-secret-123"}

    first = client.post("/v1/analyze", headers=headers, json=_sample_request(user_id=21))
    assert first.status_code == 200
    assert first.json()["cached"] is False

    second = client.post("/v1/analyze", headers=headers, json=_sample_request(user_id=21))
    assert second.status_code == 200
    assert second.json()["cached"] is True

    other_user = client.post("/v1/analyze", headers=headers, json=_sample_request(user_id=22))
    assert other_user.status_code == 200
    assert other_user.json()["cached"] is False

    weekly = client.get("/v1/analysis/weekly?user_id=21", headers=headers)
    assert weekly.status_code == 200
    assert weekly.json()["available"] is True

    monthly = client.get("/v1/analysis/monthly?user_id=21", headers=headers)
    assert monthly.status_code == 200
    assert monthly.json()["available"] is True

    insights = client.get("/v1/insights?user_id=21", headers=headers)
    assert insights.status_code == 200
    assert insights.json()["available"] is True

    recs = client.get("/v1/recommendations?user_id=21", headers=headers)
    assert recs.status_code == 200
    assert recs.json()["available"] is True


def test_8_cycling_demo_uses_local_ml_engine_and_is_clearly_labeled() -> None:
    client = _make_client()
    assert client.get("/v1/demo/cycling").status_code == 401

    resp = client.get("/v1/demo/cycling", headers={"X-Internal-Service-Token": "test-internal-secret-123"})
    assert resp.status_code == 200
    body = resp.json()
    assert body["is_demo"] is True
    assert body["demo_title"] == "CYCLING DEMO ANALYSIS"
    assert body["demo_banner"] == "CYCLING DEMO ANALYSIS – ILLUSTRATIVE DATA"
    assert "DEMO DATA" in body["demo_disclaimer"]
    assert body["overview"]["total_rides"] == 14
    assert body["overview"]["total_distance_km"] == 210.0
    assert len(body["weekly_breakdown"]) == 4
    assert body["analysis"]["model_used"] == "kinetra-python-ml-v1"
    assert body["analysis"]["data_sufficiency"] == "sufficient"
    assert len(body["analysis"]["personalized_recommendations"]) >= 1


def test_9_running_demo_uses_local_ml_engine_and_is_clearly_labeled() -> None:
    client = _make_client()
    assert client.get("/v1/demo/running").status_code == 401

    resp = client.get(
        "/v1/demo/running?analysis_type=weekly",
        headers={"X-Internal-Service-Token": "test-internal-secret-123"},
    )
    assert resp.status_code == 200
    body = resp.json()
    assert body["is_demo"] is True
    assert body["sport"] == "running"
    assert body["demo_banner"] == "RUNNING DEMO ANALYSIS – ILLUSTRATIVE DATA"
    assert body["overview"]["total_sessions"] == 15
    assert body["overview"]["total_distance_km"] == 84.0
    assert len(body["weekly_breakdown"]) == 4
    assert body["analysis"]["analysis_type"] == "weekly"
    assert body["analysis"]["model_used"] == "kinetra-python-ml-v1"
