from __future__ import annotations

from dataclasses import dataclass
import numpy as np
import pandas as pd
from sklearn.ensemble import IsolationForest
from sklearn.linear_model import LinearRegression

from app.schemas import (
    AnalyzedDataSummary,
    FitnessAnalysisRequest,
    SuggestedFitnessGoals,
)


@dataclass(frozen=True)
class LocalIntelligenceOutput:
    weekly_analysis: str
    monthly_analysis: str
    performance_improvements: list[str]
    areas_to_improve: list[str]
    personalized_recommendations: list[str]
    heart_rate_insights: str
    suggested_goals: SuggestedFitnessGoals
    data_limitations: list[str]
    model_used: str


def _format_duration_human(seconds: int) -> str:
    if seconds <= 0:
        return "0 min"
    hours = seconds // 3600
    mins = (seconds % 3600) // 60
    if hours > 0:
        return f"{hours}h {mins}m"
    return f"{max(1, mins)} min"


def _build_dataframe(req: FitnessAnalysisRequest) -> pd.DataFrame:
    if not req.recent_activities:
        return pd.DataFrame(
            columns=[
                "activity_type",
                "distance_km",
                "duration_seconds",
                "average_speed_kmh",
                "average_heart_rate",
                "activity_date",
            ]
        )

    records = [a.model_dump() for a in req.recent_activities]
    df = pd.DataFrame(records)
    df["activity_date"] = pd.to_datetime(df["activity_date"], errors="coerce")
    df = df.dropna(subset=["activity_date"]).sort_values("activity_date").reset_index(drop=True)
    df["distance_km"] = pd.to_numeric(df["distance_km"], errors="coerce").fillna(0.0).clip(lower=0.0)
    df["duration_seconds"] = pd.to_numeric(df["duration_seconds"], errors="coerce").fillna(0).clip(lower=0)
    df["average_speed_kmh"] = pd.to_numeric(df["average_speed_kmh"], errors="coerce")
    df["average_heart_rate"] = pd.to_numeric(df["average_heart_rate"], errors="coerce")
    return df


def _classify_athlete_profile(req: FitnessAnalysisRequest) -> str:
    sb = req.monthly.sport_breakdown
    totals = {
        "Running": sb.running_km,
        "Walking": sb.walking_km,
        "Cycling": sb.cycling_km,
        "Multi-Sport / Other": sb.other_km,
    }
    total_km = sum(totals.values())
    if total_km <= 0.0:
        return "Base Builder"
    dominant_sport, dominant_km = max(totals.items(), key=lambda kv: kv[1])
    if dominant_km / total_km < 0.55 and sum(1 for v in totals.values() if v > 0.0) >= 2:
        return "Multi-Sport Athlete"
    return {
        "Running": "Runner",
        "Walking": "Active Walker",
        "Cycling": "Cyclist",
        "Multi-Sport / Other": "Multi-Sport Athlete",
    }.get(dominant_sport, "Athlete")


class LocalFitnessIntelligence:
    """
    100% local Python fitness intelligence engine powered by NumPy, Pandas, and Scikit-learn.
    Never calls external AI APIs or fabricates missing sensor measurements.
    """

    def __init__(self, model_name: str = "kinetra-python-ml-v1") -> None:
        self._model_name = model_name

    def analyze(
        self,
        req: FitnessAnalysisRequest,
        summary: AnalyzedDataSummary,
    ) -> LocalIntelligenceOutput:
        df = _build_dataframe(req)
        sufficiency = summary.data_sufficiency
        profile_label = _classify_athlete_profile(req)

        improvements: list[str] = []
        areas_to_improve: list[str] = []
        recommendations: list[str] = []
        limitations: list[str] = []

        used_ml = False

        # ------------------------------------------------------------------
        # 1. Weekly & Monthly statistical narrative (no fabricated metrics)
        # ------------------------------------------------------------------
        w = req.weekly
        m = req.monthly

        if w.activities_count == 0:
            weekly_text = (
                f"No completed workouts were recorded in the last 7 days "
                f"(previous week: {w.previous_week_distance_km:.1f} km across "
                f"{w.previous_week_activities_count} session(s))."
            )
        else:
            delta_phrase = ""
            if summary.weekly_change_percent is not None:
                sign = "+" if summary.weekly_change_percent > 0 else ""
                delta_phrase = f" ({sign}{summary.weekly_change_percent:.1f}% vs. previous week)"
            pace_phrase = f", avg pace {w.average_pace_str}/km" if w.average_pace_str else ""
            weekly_text = (
                f"You completed {w.activities_count} session(s) across {w.active_days_count} active day(s) "
                f"totaling {w.total_distance_km:.2f} km{delta_phrase} in {_format_duration_human(w.total_duration_seconds)}"
                f"{pace_phrase}. Consistency: {summary.consistency_label}."
            )

        if m.activities_count == 0:
            monthly_text = (
                "No completed workouts were recorded in the past 30 days. "
                "Record walks, runs, rides, or swims with KINETRA GPS or Health Connect to unlock trend modeling."
            )
        else:
            m_delta_phrase = ""
            if summary.monthly_change_percent is not None:
                sign = "+" if summary.monthly_change_percent > 0 else ""
                m_delta_phrase = f" ({sign}{summary.monthly_change_percent:.1f}% vs. prior 30 days)"
            monthly_text = (
                f"Over the last 30 days ({profile_label} profile), you logged {m.activities_count} workout(s) "
                f"covering {m.total_distance_km:.2f} km{m_delta_phrase} in "
                f"{_format_duration_human(m.total_duration_seconds)}."
            )

        # ------------------------------------------------------------------
        # 2. Period-over-period performance comparisons
        # ------------------------------------------------------------------
        if summary.weekly_change_percent is not None:
            if summary.weekly_change_percent >= 10.0:
                improvements.append(
                    f"Weekly distance increased by +{summary.weekly_change_percent:.1f}% "
                    f"({w.previous_week_distance_km:.1f} km -> {w.total_distance_km:.1f} km)."
                )
            elif summary.weekly_change_percent <= -20.0:
                areas_to_improve.append(
                    f"Weekly distance decreased by {summary.weekly_change_percent:.1f}% compared with last week."
                )

        if w.activities_count > w.previous_week_activities_count and w.activities_count >= 2:
            improvements.append(
                f"Workout frequency rose from {w.previous_week_activities_count} to {w.activities_count} sessions this week."
            )
        elif w.previous_week_activities_count >= 3 and w.activities_count < w.previous_week_activities_count:
            areas_to_improve.append(
                f"Activity frequency dipped from {w.previous_week_activities_count} to {w.activities_count} sessions."
            )

        if req.health_connect and req.health_connect.today_steps is not None:
            steps = req.health_connect.today_steps
            if steps >= 8000:
                improvements.append(f"Daily step count reached {steps:,} steps from Health Connect.")
            elif steps < 3000:
                areas_to_improve.append(f"Today's Health Connect step count is low ({steps:,} steps).")

        # ------------------------------------------------------------------
        # 3. Scikit-learn ML modeling (ONLY when >= 5 valid sessions exist)
        # ------------------------------------------------------------------
        predicted_next_km: float | None = None
        if len(df) >= 5:
            used_ml = True
            X = np.arange(len(df), dtype=float).reshape(-1, 1)
            y_dist = df["distance_km"].to_numpy(dtype=float)

            reg = LinearRegression()
            reg.fit(X, y_dist)
            slope_km_per_session = float(reg.coef_[0])
            predicted_next_km = max(0.5, round(float(reg.predict(np.array([[float(len(df))]]))[0]), 2))

            if slope_km_per_session >= 0.15:
                improvements.append(
                    f"ML linear trend shows steady distance progression (+{slope_km_per_session:.2f} km per session; "
                    f"projected next session ~{predicted_next_km:.1f} km)."
                )
            elif slope_km_per_session <= -0.15:
                areas_to_improve.append(
                    f"ML distance trend is sloping downward ({slope_km_per_session:.2f} km per session)."
                )

            # Speed/pace trend where speed is genuinely recorded
            speed_df = df.dropna(subset=["average_speed_kmh"])
            if len(speed_df) >= 5:
                xs = np.arange(len(speed_df), dtype=float).reshape(-1, 1)
                ys = speed_df["average_speed_kmh"].to_numpy(dtype=float)
                speed_reg = LinearRegression().fit(xs, ys)
                speed_slope = float(speed_reg.coef_[0])
                if speed_slope >= 0.08:
                    improvements.append(
                        f"Average speed is trending upward (+{speed_slope:.2f} km/h per recorded session)."
                    )

            # Anomaly / unusual load detection via IsolationForest when >= 6 sessions
            if len(df) >= 6:
                features = df[["distance_km", "duration_seconds"]].to_numpy(dtype=float)
                iso = IsolationForest(contamination=0.15, random_state=42)
                labels = iso.fit_predict(features)
                latest_is_anomaly = int(labels[-1]) == -1
                median_dist = float(np.median(y_dist))
                if latest_is_anomaly and float(y_dist[-1]) > median_dist * 1.45:
                    areas_to_improve.append(
                        f"Your latest session ({y_dist[-1]:.1f} km) was significantly above your personal median ({median_dist:.1f} km)."
                    )
                    recommendations.append(
                        "Schedule a light recovery day or easy 20-minute walk after your recent high-volume session."
                    )
        else:
            limitations.append(
                f"Trend regression requires at least 5 recorded workouts (currently {len(df)}). Using transparent statistical rules."
            )

        # ------------------------------------------------------------------
        # 4. Safe, personalized coaching recommendations
        # ------------------------------------------------------------------
        # Recovery check: high weekly spike vs previous week
        if w.previous_week_distance_km >= 5.0 and w.total_distance_km > w.previous_week_distance_km * 1.5:
            recommendations.append(
                "Your weekly volume jumped by over 50% compared with last week. Prioritize a recovery day and avoid sudden mileage spikes."
            )

        if w.activities_count == 0:
            recommendations.append(
                "Start with a relaxed 20-30 minute walk or easy jog this week to rebuild momentum safely."
            )
        elif w.active_days_count <= 2:
            recommendations.append(
                f"Aim for {min(4, max(2, w.active_days_count + 1))} active days next week by adding one short 2-3 km easy session."
            )

        # Gradual progression suggestion
        if w.total_distance_km > 0.0 and w.total_distance_km <= max(1.0, w.previous_week_distance_km * 1.35):
            next_week_target = round(min(w.total_distance_km * 1.10, w.total_distance_km + 5.0), 1)
            recommendations.append(
                f"Maintain your momentum with a gradual ~10% weekly distance target of {next_week_target:.1f} km."
            )

        if req.personal_bests and req.personal_bests.longest_distance_km:
            improvements.append(
                f"Recorded personal best distance in this window: {req.personal_bests.longest_distance_km:.2f} km."
            )

        if not improvements:
            if sufficiency == "insufficient":
                improvements.append("No completed activities recorded yet to measure performance gains.")
            else:
                improvements.append("You have established baseline activity data for future week-over-week tracking.")

        if not areas_to_improve:
            if sufficiency == "insufficient":
                areas_to_improve.append("Log your first walking, running, or cycling workout to begin trend tracking.")
            else:
                areas_to_improve.append("Keep alternating moderate effort days with easy recovery days for sustainable progress.")

        if not recommendations:
            recommendations.append(
                "Continue logging sessions consistently and keep weekly volume increases within 10%."
            )

        # ------------------------------------------------------------------
        # 5. Honest historical heart-rate insights (never fake live BPM)
        # ------------------------------------------------------------------
        hr = req.heart_rate
        if hr.readings_count > 0 and hr.average_bpm is not None:
            sources_str = ", ".join(hr.sources) if hr.sources else "recorded workout telemetry"
            range_str = (
                f" (range {hr.min_recorded_bpm}-{hr.max_recorded_bpm} bpm)"
                if hr.min_recorded_bpm is not None and hr.max_recorded_bpm is not None
                else ""
            )
            hr_text = (
                f"Historical average heart rate across {hr.readings_count} recorded session(s) is "
                f"{hr.average_bpm} bpm{range_str} from {sources_str}. "
                f"These are historical workout averages, not live real-time BPM."
            )
        else:
            hr_text = (
                "No historical heart-rate readings were available in your recent workouts. "
                "Sync a heart-rate-capable wearable (such as Fastrack Volt S1) or Health Connect workouts to include heart-rate analysis."
            )
            limitations.append("No historical heart-rate readings were available for this analysis period.")

        # ------------------------------------------------------------------
        # 6. Safe, realistic suggested goals
        # ------------------------------------------------------------------
        base_week = w.total_distance_km if w.total_distance_km > 0 else max(3.0, w.previous_week_distance_km)
        suggested_week_km = round(min(base_week * 1.10, base_week + 5.0), 1)
        base_month = m.total_distance_km if m.total_distance_km > 0 else round(suggested_week_km * 4.0, 1)
        suggested_month_km = round(min(base_month * 1.10, base_month + 15.0), 1)
        suggested_sessions = min(6, max(2, w.activities_count + (1 if w.activities_count < 4 else 0)))

        return LocalIntelligenceOutput(
            weekly_analysis=weekly_text,
            monthly_analysis=monthly_text,
            performance_improvements=improvements[:5],
            areas_to_improve=areas_to_improve[:5],
            personalized_recommendations=recommendations[:5],
            heart_rate_insights=hr_text,
            suggested_goals=SuggestedFitnessGoals(
                weekly_distance_km=suggested_week_km,
                monthly_distance_km=suggested_month_km,
                weekly_sessions_target=suggested_sessions,
                sport_focus_note=f"Profile: {profile_label}. Build consistency safely before increasing intensity.",
            ),
            data_limitations=limitations[:5],
            model_used=self._model_name if used_ml else "kinetra-python-stats-v1",
        )
