package com.example.appmobile.storage

import android.content.SharedPreferences
import com.example.appmobile.FinancialGoal
import org.json.JSONArray
import org.json.JSONObject

object GoalStorage {
    const val GOALS_JSON_KEY = "goals_json"
    const val LEGACY_GOALS_KEY = "goals"

    fun serialize(goals: List<FinancialGoal>): String {
        val jsonArray = JSONArray()
        goals.forEach { goal ->
            val jsonObject = JSONObject()
                .put("title", goal.title)
                .put("description", goal.description)
                .put("savedAmount", goal.savedAmount)
                .put("targetAmount", goal.targetAmount)
                .put("progress", goal.progress)
                .put("dailyContribution", goal.dailyContribution)
                .put("expectedDate", goal.expectedDate)
            jsonArray.put(jsonObject)
        }
        return jsonArray.toString()
    }

    fun deserialize(json: String?): MutableList<FinancialGoal> {
        if (json.isNullOrBlank()) {
            return mutableListOf()
        }

        val goals = mutableListOf<FinancialGoal>()
        val jsonArray = JSONArray(json)
        for (index in 0 until jsonArray.length()) {
            val jsonObject = jsonArray.optJSONObject(index) ?: continue
            goals.add(
                FinancialGoal(
                    title = jsonObject.optString("title"),
                    description = jsonObject.optString("description"),
                    savedAmount = jsonObject.optInt("savedAmount"),
                    targetAmount = jsonObject.optInt("targetAmount"),
                    progress = jsonObject.optInt("progress"),
                    dailyContribution = jsonObject.optInt("dailyContribution"),
                    expectedDate = jsonObject.optString("expectedDate")
                )
            )
        }
        return goals
    }

    fun loadGoals(preferences: SharedPreferences): MutableList<FinancialGoal> {
        val json = preferences.getString(GOALS_JSON_KEY, null)
        return deserialize(json)
    }

    fun saveGoals(preferences: SharedPreferences, goals: List<FinancialGoal>) {
        val json = serialize(goals)
        preferences.edit()
            .putString(GOALS_JSON_KEY, json)
            .remove(LEGACY_GOALS_KEY)
            .apply()
    }
}
