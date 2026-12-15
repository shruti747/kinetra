from __future__ import annotations

from datetime import datetime, timedelta, timezone
from typing import Literal
from pydantic import BaseModel

from app.analysis_engine import FitnessAnalysisEngine
from app.schemas import (
    FitnessAnalysisRequest,
    FitnessAnalysisResponse,
    HeartRateSummary,
    MonthlyStats,
    PersonalBestSummary,
    RecentActivitySummary,
    SportBreakdown,
    UserFitnessGoals,
    WeeklyStats,
)


class SportDemoSession(BaseModel):
    week_label: str
    activity_date: str
    distance_km: float
    duration_seconds: int
    average_speed_kmh: float
    average_pace: str
    illustrative_heart_rate_bpm: int | None = None


class SportDemoWeekSummary(BaseModel):
    week_label: str
    distance_km: float
    sessions_count: int
    rides_count: int  # kept for cycling backwards-compatibility
    average_speed_kmh: float
    average_pace: str
    duration_seconds: int


class SportDemoOverview(BaseModel):
    sport: Literal["running", "cycling"]
    total_distance_km: float
    total_sessions: int
    total_rides: int  # kept for cycling backwards-compatibility
    total_duration_seconds: int
    average_speed_kmh: float
    weekly_distance_km: float
    average_session_duration_seconds: int
    average_ride_duration_seconds: int
    average_pace: str


class SportDemoResponse(BaseModel):
    is_demo: bool = True
    sport: Literal["running", "cycling"]
    demo_title: str
    demo_banner: str
    demo_disclaimer: str
    overview: SportDemoOverview
    weekly_breakdown: list[SportDemoWeekSummary]
    sample_sessions: list[SportDemoSession]
    sample_rides: list[SportDemoSession]
    analysis_techniques: list[str]
    analysis: FitnessAnalysisResponse


def _format_pace(distance_km: float, duration_seconds: int) -> str:
    if distance_km <= 0.0 or duration_seconds <= 0:
        return "0'00\""
    sec_per_km = int(round(duration_seconds / distance_km))
    mins = sec_per_km // 60
    secs = sec_per_km % 60
    return f"{mins}'{secs:02d}\""


def _build_sessions(
    raw_schedule: list[tuple[int, str, float, float, int]],
    reference_now: datetime | None = None,
) -> list[SportDemoSession]:
    now = (reference_now or datetime.now(timezone.utc)).replace(
        hour=6, minute=30, second=0, microsecond=0
    )
    sessions: list[SportDemoSession] = []
    for days_ago, week_label, dist_km, speed_kmh, hr_bpm in raw_schedule:
        dt = now - timedelta(days=days_ago)
        duration_sec = int(round((dist_km / speed_kmh) * 3600.0))
        sessions.append(
            SportDemoSession(
                week_label=week_label,
                activity_date=dt.strftime("%Y-%m-%d %H:%M:%S"),
                distance_km=round(dist_km, 2),
                duration_seconds=duration_sec,
                average_speed_kmh=round(speed_kmh, 2),
                average_pace=_format_pace(dist_km, duration_sec),
                illustrative_heart_rate_bpm=hr_bpm,
            )
        )
    return sessions


def build_sample_cycling_sessions(reference_now: datetime | None = None) -> list[SportDemoSession]:
    # 14 rides across 4 weeks = 210.0 km
    return _build_sessions(
        [
            (26, "Week 1", 9.5, 18.2, 134),
            (24, "Week 1", 10.5, 18.6, 136),
            (22, "Week 1", 12.0, 19.0, 138),
            (19, "Week 2", 13.5, 19.4, 139),
            (17, "Week 2", 15.0, 19.8, 141),
            (15, "Week 2", 17.0, 20.1, 143),
            (13, "Week 3", 12.5, 20.5, 142),
            (11, "Week 3", 14.5, 20.9, 145),
            (9, "Week 3", 13.0, 21.2, 144),
            (8, "Week 3", 18.0, 21.4, 148),
            (6, "Week 4", 16.0, 21.6, 145),
            (4, "Week 4", 18.5, 22.1, 147),
            (2, "Week 4", 17.5, 22.4, 146),
            (1, "Week 4", 22.5, 22.8, 151),
        ],
        reference_now=reference_now,
    )


def build_sample_running_sessions(reference_now: datetime | None = None) -> list[SportDemoSession]:
    # 15 runs across 4 weeks = 84.0 km
    return _build_sessions(
        [
            (26, "Week 1", 4.5, 9.4, 145),
            (24, "Week 1", 4.8, 9.6, 147),
            (22, "Week 1", 5.2, 9.8, 149),
            (20, "Week 2", 4.5, 9.9, 148),
            (18, "Week 2", 5.0, 10.1, 151),
            (16, "Week 2", 4.5, 10.2, 150),
            (15, "Week 2", 5.0, 10.3, 153),
            (13, "Week 3", 5.5, 10.4, 152),
            (11, "Week 3", 6.0, 10.6, 155),
            (9, "Week 3", 5.5, 10.7, 154),
            (8, "Week 3", 6.5, 10.8, 158),
            (6, "Week 4", 6.0, 10.9, 155),
            (4, "Week 4", 6.8, 11.1, 159),
            (2, "Week 4", 6.2, 11.2, 157),
            (1, "Week 4", 8.0, 11.4, 163),
        ],
        reference_now=reference_now,
    )


def generate_sport_demo_analysis(
    engine: FitnessAnalysisEngine,
    sport: Literal["running", "cycling"],
    analysis_type: Literal["weekly", "monthly", "comprehensive"] = "comprehensive",
) -> SportDemoResponse:
    sessions = (
        build_sample_running_sessions()
        if sport == "running"
        else build_sample_cycling_sessions()
    )

    week_buckets: dict[str, list[SportDemoSession]] = {
        "Week 1": [],
        "Week 2": [],
        "Week 3": [],
        "Week 4": [],
    }
    for s in sessions:
        week_buckets[s.week_label].append(s)

    weekly_breakdown: list[SportDemoWeekSummary] = []
    for label in ["Week 1", "Week 2", "Week 3", "Week 4"]:
        items = week_buckets[label]
        w_dist = round(sum(x.distance_km for x in items), 2)
        w_dur = sum(x.duration_seconds for x in items)
        w_speed = round(w_dist / (w_dur / 3600.0), 2) if w_dur > 0 else 0.0
        weekly_breakdown.append(
            SportDemoWeekSummary(
                week_label=label,
                distance_km=w_dist,
                sessions_count=len(items),
                rides_count=len(items),
                average_speed_kmh=w_speed,
                average_pace=_format_pace(w_dist, w_dur),
                duration_seconds=w_dur,
            )
        )

    w4 = weekly_breakdown[3]
    w3 = weekly_breakdown[2]
    total_dist = round(sum(s.distance_km for s in sessions), 2)
    total_dur = sum(s.duration_seconds for s in sessions)
    total_sessions = len(sessions)
    overall_speed = round(total_dist / (total_dur / 3600.0), 2) if total_dur > 0 else 0.0
    avg_dur = int(round(total_dur / total_sessions)) if total_sessions > 0 else 0
    overall_pace = _format_pace(total_dist, total_dur)

    hr_values = [
        s.illustrative_heart_rate_bpm
        for s in sessions
        if s.illustrative_heart_rate_bpm is not None
    ]
    longest_session = max(sessions, key=lambda s: s.distance_km)
    longest_dur_session = max(sessions, key=lambda s: s.duration_seconds)
    fastest_run_pace = (
        max(sessions, key=lambda s: s.average_speed_kmh).average_pace
        if sport == "running"
        else None
    )

    sport_label = "Running" if sport == "running" else "Cycling"
    synthetic_user_id = 999998 if sport == "running" else 999999
    sport_breakdown_w = (
        SportBreakdown(running_km=w4.distance_km)
        if sport == "running"
        else SportBreakdown(cycling_km=w4.distance_km)
    )
    sport_breakdown_m = (
        SportBreakdown(running_km=total_dist)
        if sport == "running"
        else SportBreakdown(cycling_km=total_dist)
    )

    req = FitnessAnalysisRequest(
        user_id=synthetic_user_id,
        analysis_type=analysis_type,
        analysis_period=f"4-Week {sport_label} Demo",
        force_refresh=False,
        weekly=WeeklyStats(
            total_distance_km=w4.distance_km,
            previous_week_distance_km=w3.distance_km,
            activities_count=w4.sessions_count,
            previous_week_activities_count=w3.sessions_count,
            total_duration_seconds=w4.duration_seconds,
            active_days_count=min(7, w4.sessions_count),
            average_pace_str=w4.average_pace,
            average_speed_kmh=w4.average_speed_kmh,
            sport_breakdown=sport_breakdown_w,
        ),
        monthly=MonthlyStats(
            total_distance_km=total_dist,
            previous_month_distance_km=round(total_dist * 0.78, 2),
            activities_count=total_sessions,
            previous_month_activities_count=max(1, total_sessions - 3),
            total_duration_seconds=total_dur,
            average_pace_str=overall_pace,
            average_speed_kmh=overall_speed,
            sport_breakdown=sport_breakdown_m,
        ),
        heart_rate=HeartRateSummary(
            average_bpm=int(round(sum(hr_values) / len(hr_values))) if hr_values else None,
            max_recorded_bpm=max(hr_values) if hr_values else None,
            min_recorded_bpm=min(hr_values) if hr_values else None,
            readings_count=len(hr_values),
            sources=[f"Illustrative {sport_label} Demo Telemetry"],
            is_historical_only=True,
        ),
        goals=UserFitnessGoals(
            weekly_distance_target_km=30.0 if sport == "running" else 80.0,
            monthly_distance_target_km=100.0 if sport == "running" else 250.0,
            weekly_sessions_target=4,
            preferred_sports=sport_label,
        ),
        recent_activities=[
            RecentActivitySummary(
                activity_type=sport,
                distance_km=s.distance_km,
                duration_seconds=s.duration_seconds,
                average_pace=s.average_pace,
                average_speed_kmh=s.average_speed_kmh,
                average_heart_rate=s.illustrative_heart_rate_bpm,
                source="demo_sample",
                device_provider=f"{sport_label} Demo Dataset",
                activity_date=s.activity_date,
            )
            for s in sessions
        ],
        personal_bests=PersonalBestSummary(
            longest_distance_km=longest_session.distance_km,
            longest_duration_seconds=longest_dur_session.duration_seconds,
            fastest_running_pace=fastest_run_pace,
        ),
    )

    analysis_result = engine.analyze(req)
    banner = (
        "RUNNING DEMO ANALYSIS – ILLUSTRATIVE DATA"
        if sport == "running"
        else "CYCLING DEMO ANALYSIS – ILLUSTRATIVE DATA"
    )
    title = "RUNNING DEMO ANALYSIS" if sport == "running" else "CYCLING DEMO ANALYSIS"

    return SportDemoResponse(
        is_demo=True,
        sport=sport,
        demo_title=title,
        demo_banner=banner,
        demo_disclaimer="DEMO DATA – NOT REAL USER ACTIVITY. Illustrative sample data – not actual user activity.",
        overview=SportDemoOverview(
            sport=sport,
            total_distance_km=total_dist,
            total_sessions=total_sessions,
            total_rides=total_sessions,
            total_duration_seconds=total_dur,
            average_speed_kmh=overall_speed,
            weekly_distance_km=w4.distance_km,
            average_session_duration_seconds=avg_dur,
            average_ride_duration_seconds=avg_dur,
            average_pace=overall_pace,
        ),
        weekly_breakdown=weekly_breakdown,
        sample_sessions=sessions,
        sample_rides=sessions,
        analysis_techniques=[
            f"Statistical aggregation (Pandas + NumPy): 4-week {sport_label.lower()} totals, weekly distance deltas, and average pace/speed.",
            f"Machine Learning trend regression (Scikit-learn LinearRegression): distance & speed progression slopes across {total_sessions} sample sessions.",
            "Machine Learning anomaly detection (Scikit-learn IsolationForest): unusual training load detection relative to personal median.",
            "Rule-based coaching engine: gradual ~10% progression targets and recovery guidance.",
        ],
        analysis=analysis_result,
    )
