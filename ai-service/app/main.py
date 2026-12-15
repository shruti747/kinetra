from __future__ import annotations

from typing import Literal
from fastapi import Depends, FastAPI, Query

from app.analysis_engine import FitnessAnalysisEngine
from app.config import Settings, load_settings
from app.local_ml_engine import LocalFitnessIntelligence
from app.schemas import FitnessAnalysisRequest, FitnessAnalysisResponse
from app.security import verify_internal_service_token
from app.sport_demos import SportDemoResponse, generate_sport_demo_analysis

_settings = load_settings()
_engine = FitnessAnalysisEngine(
    local_intelligence=LocalFitnessIntelligence(model_name=_settings.engine_model),
    cache_ttl_minutes=_settings.cache_ttl_minutes,
)


def get_analysis_engine() -> FitnessAnalysisEngine:
    return _engine


def get_app_settings() -> Settings:
    return _settings


app = FastAPI(
    title="KINETRA Local Python AI Fitness Intelligence",
    version="2.0.0",
    docs_url=None,
    redoc_url=None,
)


@app.get("/health")
def health_check() -> dict[str, str]:
    """Public-safe liveness check returning zero secrets."""
    return {
        "status": "ok",
        "service": "kinetra-ai-service",
        "engine": "local-python-ml",
        "external_ai": "none",
    }


@app.get(
    "/v1/models/status",
    dependencies=[Depends(verify_internal_service_token)],
)
def model_status(settings: Settings = Depends(get_app_settings)) -> dict[str, object]:
    """Internal diagnostic endpoint confirming local Python ML readiness without external API keys."""
    return {
        "configured": True,
        "model": settings.engine_model,
        "sdk": "numpy+pandas+scikit-learn",
        "external_ai": "none",
        "environment": settings.app_env,
    }


@app.post(
    "/v1/analyze",
    response_model=FitnessAnalysisResponse,
    dependencies=[Depends(verify_internal_service_token)],
)
def analyze_fitness(
    request: FitnessAnalysisRequest,
    engine: FitnessAnalysisEngine = Depends(get_analysis_engine),
) -> FitnessAnalysisResponse:
    return engine.analyze(request)


@app.get(
    "/v1/analysis/weekly",
    dependencies=[Depends(verify_internal_service_token)],
)
def get_weekly_analysis(
    user_id: int = Query(..., gt=0),
    engine: FitnessAnalysisEngine = Depends(get_analysis_engine),
) -> dict[str, object]:
    latest = engine.get_latest_for_user(user_id)
    if not latest:
        return {
            "available": False,
            "user_id": user_id,
            "message": "No cached weekly analysis yet. Trigger POST /v1/analyze with user activity data first.",
        }
    return {
        "available": True,
        "user_id": user_id,
        "weekly_analysis": latest.weekly_analysis,
        "summary": latest.analyzed_data_summary.model_dump(),
        "model_used": latest.model_used,
        "generated_at": latest.generated_at,
    }


@app.get(
    "/v1/analysis/monthly",
    dependencies=[Depends(verify_internal_service_token)],
)
def get_monthly_analysis(
    user_id: int = Query(..., gt=0),
    engine: FitnessAnalysisEngine = Depends(get_analysis_engine),
) -> dict[str, object]:
    latest = engine.get_latest_for_user(user_id)
    if not latest:
        return {
            "available": False,
            "user_id": user_id,
            "message": "No cached monthly analysis yet. Trigger POST /v1/analyze with user activity data first.",
        }
    return {
        "available": True,
        "user_id": user_id,
        "monthly_analysis": latest.monthly_analysis,
        "summary": latest.analyzed_data_summary.model_dump(),
        "model_used": latest.model_used,
        "generated_at": latest.generated_at,
    }


@app.get(
    "/v1/insights",
    dependencies=[Depends(verify_internal_service_token)],
)
def get_insights(
    user_id: int = Query(..., gt=0),
    engine: FitnessAnalysisEngine = Depends(get_analysis_engine),
) -> dict[str, object]:
    latest = engine.get_latest_for_user(user_id)
    if not latest:
        return {
            "available": False,
            "user_id": user_id,
            "performance_improvements": [],
            "areas_to_improve": [],
            "heart_rate_insights": "",
        }
    return {
        "available": True,
        "user_id": user_id,
        "performance_improvements": latest.performance_improvements,
        "areas_to_improve": latest.areas_to_improve,
        "heart_rate_insights": latest.heart_rate_insights,
        "data_limitations": latest.data_limitations,
        "model_used": latest.model_used,
    }


@app.get(
    "/v1/demo/cycling",
    response_model=SportDemoResponse,
    dependencies=[Depends(verify_internal_service_token)],
)
def get_cycling_demo(
    analysis_type: Literal["weekly", "monthly", "comprehensive"] = Query(default="comprehensive"),
    engine: FitnessAnalysisEngine = Depends(get_analysis_engine),
) -> SportDemoResponse:
    """
    Runs the local Python ML & statistical engine on an isolated 4-week illustrative cycling dataset.
    Never reads or writes real user activity records.
    """
    return generate_sport_demo_analysis(engine, sport="cycling", analysis_type=analysis_type)


@app.get(
    "/v1/demo/running",
    response_model=SportDemoResponse,
    dependencies=[Depends(verify_internal_service_token)],
)
def get_running_demo(
    analysis_type: Literal["weekly", "monthly", "comprehensive"] = Query(default="comprehensive"),
    engine: FitnessAnalysisEngine = Depends(get_analysis_engine),
) -> SportDemoResponse:
    """
    Runs the local Python ML & statistical engine on an isolated 4-week illustrative running dataset.
    Never reads or writes real user activity records.
    """
    return generate_sport_demo_analysis(engine, sport="running", analysis_type=analysis_type)


@app.get(
    "/v1/recommendations",
    dependencies=[Depends(verify_internal_service_token)],
)
def get_recommendations(
    user_id: int = Query(..., gt=0),
    engine: FitnessAnalysisEngine = Depends(get_analysis_engine),
) -> dict[str, object]:
    latest = engine.get_latest_for_user(user_id)
    if not latest:
        return {
            "available": False,
            "user_id": user_id,
            "personalized_recommendations": [],
            "suggested_goals": None,
        }
    return {
        "available": True,
        "user_id": user_id,
        "personalized_recommendations": latest.personalized_recommendations,
        "suggested_goals": latest.suggested_goals.model_dump(),
        "model_used": latest.model_used,
    }


@app.get(
    "/v1/demo/cycling",
    response_model=SportDemoResponse,
    dependencies=[Depends(verify_internal_service_token)],
)
def get_cycling_demo(
    analysis_type: Literal["weekly", "monthly", "comprehensive"] = Query(default="comprehensive"),
    engine: FitnessAnalysisEngine = Depends(get_analysis_engine),
) -> SportDemoResponse:
    """
    Runs the local Python ML & statistical engine on an isolated 4-week illustrative cycling dataset.
    Never reads or writes real user activity records.
    """
    return generate_sport_demo_analysis(engine, sport="cycling", analysis_type=analysis_type)


@app.get(
    "/v1/demo/running",
    response_model=SportDemoResponse,
    dependencies=[Depends(verify_internal_service_token)],
)
def get_running_demo(
    analysis_type: Literal["weekly", "monthly", "comprehensive"] = Query(default="comprehensive"),
    engine: FitnessAnalysisEngine = Depends(get_analysis_engine),
) -> SportDemoResponse:
    """
    Runs the local Python ML & statistical engine on an isolated 4-week illustrative running dataset.
    Never reads or writes real user activity records.
    """
    return generate_sport_demo_analysis(engine, sport="running", analysis_type=analysis_type)
