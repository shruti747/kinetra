from __future__ import annotations

from typing import Literal
from pydantic import BaseModel, Field, field_validator


class SportBreakdown(BaseModel):
    walking_km: float = Field(default=0.0, ge=0.0)
    running_km: float = Field(default=0.0, ge=0.0)
    cycling_km: float = Field(default=0.0, ge=0.0)
    other_km: float = Field(default=0.0, ge=0.0)


class WeeklyStats(BaseModel):
    total_distance_km: float = Field(default=0.0, ge=0.0)
    previous_week_distance_km: float = Field(default=0.0, ge=0.0)
    activities_count: int = Field(default=0, ge=0)
    previous_week_activities_count: int = Field(default=0, ge=0)
    total_duration_seconds: int = Field(default=0, ge=0)
    active_days_count: int = Field(default=0, ge=0, le=7)
    average_pace_str: str | None = Field(default=None, max_length=24)
    average_speed_kmh: float | None = Field(default=None, ge=0.0)
    sport_breakdown: SportBreakdown = Field(default_factory=SportBreakdown)


class MonthlyStats(BaseModel):
    total_distance_km: float = Field(default=0.0, ge=0.0)
    previous_month_distance_km: float = Field(default=0.0, ge=0.0)
    activities_count: int = Field(default=0, ge=0)
    previous_month_activities_count: int = Field(default=0, ge=0)
    total_duration_seconds: int = Field(default=0, ge=0)
    average_pace_str: str | None = Field(default=None, max_length=24)
    average_speed_kmh: float | None = Field(default=None, ge=0.0)
    sport_breakdown: SportBreakdown = Field(default_factory=SportBreakdown)


class HeartRateSummary(BaseModel):
    average_bpm: int | None = Field(default=None, ge=25, le=240)
    max_recorded_bpm: int | None = Field(default=None, ge=25, le=240)
    min_recorded_bpm: int | None = Field(default=None, ge=25, le=240)
    readings_count: int = Field(default=0, ge=0)
    sources: list[str] = Field(default_factory=list)
    is_historical_only: bool = True


class HealthConnectSummary(BaseModel):
    today_steps: int | None = Field(default=None, ge=0)
    imported_workouts_count: int = Field(default=0, ge=0)
    sources: list[str] = Field(default_factory=list)


class UserFitnessGoals(BaseModel):
    weekly_distance_target_km: float | None = Field(default=None, ge=0.0)
    monthly_distance_target_km: float | None = Field(default=None, ge=0.0)
    weekly_sessions_target: int | None = Field(default=None, ge=0)
    preferred_sports: str | None = Field(default=None, max_length=120)


class RecentActivitySummary(BaseModel):
    activity_type: str = Field(min_length=1, max_length=50)
    distance_km: float = Field(ge=0.0, le=500.0)
    duration_seconds: int = Field(ge=0)
    average_pace: str | None = Field(default=None, max_length=24)
    average_speed_kmh: float | None = Field(default=None, ge=0.0)
    average_heart_rate: int | None = Field(default=None, ge=25, le=240)
    source: str = Field(default="gps_estimate", max_length=40)
    device_provider: str | None = Field(default=None, max_length=100)
    activity_date: str = Field(min_length=4, max_length=40)


class PersonalBestSummary(BaseModel):
    longest_distance_km: float | None = Field(default=None, ge=0.0)
    longest_duration_seconds: int | None = Field(default=None, ge=0)
    fastest_running_pace: str | None = Field(default=None, max_length=24)


class FitnessAnalysisRequest(BaseModel):
    user_id: int = Field(gt=0)
    analysis_type: Literal["weekly", "monthly", "comprehensive"] = "comprehensive"
    analysis_period: str = Field(default="Last 30 days", min_length=2, max_length=80)
    force_refresh: bool = False
    weekly: WeeklyStats = Field(default_factory=WeeklyStats)
    monthly: MonthlyStats = Field(default_factory=MonthlyStats)
    heart_rate: HeartRateSummary = Field(default_factory=HeartRateSummary)
    health_connect: HealthConnectSummary | None = None
    goals: UserFitnessGoals = Field(default_factory=UserFitnessGoals)
    recent_activities: list[RecentActivitySummary] = Field(default_factory=list, max_length=50)
    personal_bests: PersonalBestSummary | None = None

    @field_validator("analysis_period")
    @classmethod
    def _clean_period(cls, v: str) -> str:
        return v.strip()


class SuggestedFitnessGoals(BaseModel):
    weekly_distance_km: float | None = Field(default=None, ge=0.0)
    monthly_distance_km: float | None = Field(default=None, ge=0.0)
    weekly_sessions_target: int | None = Field(default=None, ge=0, le=21)
    sport_focus_note: str = ""


class AnalyzedDataSummary(BaseModel):
    total_weekly_km: float
    previous_weekly_km: float
    weekly_change_percent: float | None
    weekly_activities_count: int
    total_monthly_km: float
    previous_monthly_km: float
    monthly_change_percent: float | None
    monthly_activities_count: int
    consistency_label: str
    data_sufficiency: Literal["sufficient", "limited", "insufficient"]


class FitnessAnalysisResponse(BaseModel):
    analysis_type: str
    analysis_period: str
    data_sufficiency: Literal["sufficient", "limited", "insufficient"]
    analyzed_data_summary: AnalyzedDataSummary
    weekly_analysis: str
    monthly_analysis: str
    performance_improvements: list[str]
    areas_to_improve: list[str]
    personalized_recommendations: list[str]
    heart_rate_insights: str
    suggested_goals: SuggestedFitnessGoals
    data_limitations: list[str]
    model_used: str
    generated_at: str
    cached: bool = False
