package com.kinetra.app.ui.home

import android.content.Context
import android.content.SharedPreferences
import com.kinetra.app.data.SessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Local per-user persistence for the athlete's configurable daily step goal.
 * Default is 5,000 steps; stored separately from distance/workout goals and never
 * treated as measured fitness data.
 */
object DailyStepGoalManager {

    const val DEFAULT_DAILY_STEP_GOAL = 5000
    const val MIN_DAILY_STEP_GOAL = 1000
    const val MAX_DAILY_STEP_GOAL = 100000
    val PRESET_GOALS = listOf(5000, 8000, 10000, 12000)

    private const val PREFS_NAME = "kinetra_daily_step_goal_prefs"
    private const val KEY_PREFIX = "daily_step_goal_user_"

    private var prefs: SharedPreferences? = null
    private var activeUserId: Int = -1

    private val _dailyStepGoal = MutableStateFlow(DEFAULT_DAILY_STEP_GOAL)
    val dailyStepGoal: StateFlow<Int> = _dailyStepGoal.asStateFlow()

    fun initialize(context: Context) {
        prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        setActiveUser(SessionManager.getCurrentUserId())
    }

    fun setActiveUser(userId: Int) {
        activeUserId = userId
        if (userId <= 0) {
            _dailyStepGoal.value = DEFAULT_DAILY_STEP_GOAL
            return
        }
        val stored = prefs?.getInt("$KEY_PREFIX$userId", DEFAULT_DAILY_STEP_GOAL) ?: DEFAULT_DAILY_STEP_GOAL
        _dailyStepGoal.value = validateGoal(stored) ?: DEFAULT_DAILY_STEP_GOAL
    }

    fun clearActiveUserCache() {
        activeUserId = -1
        _dailyStepGoal.value = DEFAULT_DAILY_STEP_GOAL
    }

    fun updateGoal(steps: Int): Boolean {
        val valid = validateGoal(steps) ?: return false
        _dailyStepGoal.value = valid
        val uid = if (activeUserId > 0) activeUserId else SessionManager.getCurrentUserId()
        if (uid > 0) {
            prefs?.edit()?.putInt("$KEY_PREFIX$uid", valid)?.apply()
        }
        return true
    }

    fun validateGoal(steps: Int): Int? =
        steps.takeIf { it in MIN_DAILY_STEP_GOAL..MAX_DAILY_STEP_GOAL }

    fun resetForTesting() {
        prefs = null
        activeUserId = -1
        _dailyStepGoal.value = DEFAULT_DAILY_STEP_GOAL
    }
}
