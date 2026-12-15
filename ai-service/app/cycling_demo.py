from __future__ import annotations

from app.analysis_engine import FitnessAnalysisEngine
from app.sport_demos import (
    SportDemoOverview as CyclingDemoOverview,
    SportDemoResponse as CyclingDemoResponse,
    SportDemoSession as CyclingDemoRide,
    SportDemoWeekSummary as CyclingDemoWeekSummary,
    build_sample_cycling_sessions as build_sample_cycling_rides,
    generate_sport_demo_analysis,
)


def generate_cycling_demo_analysis(engine: FitnessAnalysisEngine) -> CyclingDemoResponse:
    return generate_sport_demo_analysis(engine, sport="cycling")
