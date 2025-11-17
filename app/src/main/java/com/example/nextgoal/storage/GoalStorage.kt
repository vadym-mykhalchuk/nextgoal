package com.example.nextgoal.storage

import android.content.SharedPreferences
import com.example.nextgoal.FinancialGoal
import com.example.nextgoal.GoalCurrency
import com.example.nextgoal.RecentDeposit
import com.example.nextgoal.RecentDepositType
import com.example.nextgoal.normalizeExpectedDate
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.UUID

object GoalStorage {
    const val GOALS_JSON_KEY = "goals_json"
    const val LEGACY_GOALS_KEY = "goals"

    fun serialize(goals: List<FinancialGoal>): String {
        val jsonArray = JSONArray()
        goals.forEach { goal ->
            val recentDepositsArray = JSONArray()
            goal.recentDeposits.forEach { deposit ->
                recentDepositsArray.put(
                    JSONObject()
                        .put("title", deposit.title)
                        .put("amount", deposit.amount)
                        .put("date", deposit.date)
                        .put("createdAt", deposit.createdAt)
                        .put("currencyCode", deposit.currencyCode)
                        .put("type", deposit.type.name)
                )
            }

            val jsonObject = JSONObject()
                .put("id", goal.id)
                .put("title", goal.title)
                .put("description", goal.description)
                .put("savedAmount", goal.savedAmount)
                .put("targetAmount", goal.targetAmount)
                .put("progress", goal.progress)
                .put("dailyContribution", goal.dailyContribution)
                .put("expectedDate", normalizeExpectedDate(goal.expectedDate))
                .put("currencyCode", goal.currencyCode)
                .put("recentDeposits", recentDepositsArray)
            jsonArray.put(jsonObject)
        }
        return jsonArray.toString()
    }

    fun deserialize(json: String?): MutableList<FinancialGoal> {
        if (json.isNullOrBlank()) {
            return mutableListOf()
        }

        return try {
            val goals = mutableListOf<FinancialGoal>()
            val legacyDateFormat = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).apply {
                isLenient = false
            }
            val jsonArray = JSONArray(json)
            for (index in 0 until jsonArray.length()) {
                val jsonObject = jsonArray.optJSONObject(index) ?: continue
                val currencyCode = jsonObject.optString("currencyCode", GoalCurrency.UAH.code)
                val id = jsonObject.optString("id").takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
                val deposits = mutableListOf<RecentDeposit>()
                val depositsArray = jsonObject.optJSONArray("recentDeposits")
                if (depositsArray != null) {
                    for (depositIndex in 0 until depositsArray.length()) {
                        val depositObject = depositsArray.optJSONObject(depositIndex) ?: continue
                        val createdAtFromJson = depositObject.optLong("createdAt", -1L)
                        val fallbackCreatedAt = runCatching {
                            val legacyDate = depositObject.optString("date")
                            if (legacyDate.isNullOrBlank()) {
                                null
                            } else {
                                legacyDateFormat.parse(legacyDate)?.time
                            }
                        }.getOrNull()
                        val createdAt = when {
                            createdAtFromJson > 0 -> createdAtFromJson
                            fallbackCreatedAt != null -> fallbackCreatedAt
                            else -> System.currentTimeMillis()
                        }
                        val type = depositObject.optString("type")
                            .takeIf { it.isNotBlank() }
                            ?.let { value ->
                                runCatching { RecentDepositType.valueOf(value) }
                                    .getOrNull()
                            }
                            ?: RecentDepositType.EXTRA

                        deposits.add(
                            RecentDeposit(
                                title = depositObject.optString("title"),
                                amount = depositObject.optInt("amount"),
                                date = depositObject.optString("date"),
                                createdAt = createdAt,
                                currencyCode = depositObject.optString("currencyCode", currencyCode),
                                type = type
                            )
                        )
                    }
                }

                goals.add(
                    FinancialGoal(
                        id = id,
                        title = jsonObject.optString("title"),
                        description = jsonObject.optString("description"),
                        savedAmount = jsonObject.optInt("savedAmount"),
                        targetAmount = jsonObject.optInt("targetAmount"),
                        progress = jsonObject.optInt("progress"),
                        dailyContribution = jsonObject.optInt("dailyContribution"),
                        expectedDate = normalizeExpectedDate(jsonObject.optString("expectedDate")),
                        currencyCode = currencyCode,
                        recentDeposits = deposits
                    )
                )
            }
            goals
        } catch (exception: JSONException) {
            mutableListOf()
        }
    }

    fun loadGoals(preferences: SharedPreferences): MutableList<FinancialGoal> {
        val json = preferences.getString(GOALS_JSON_KEY, null)
        if (!json.isNullOrBlank()) {
            return deserialize(json)
        }

        val legacyGoals = preferences.getStringSet(LEGACY_GOALS_KEY, emptySet()) ?: emptySet()
        if (legacyGoals.isEmpty()) {
            return mutableListOf()
        }

        val migratedGoals = legacyGoals.mapNotNull { goalString ->
            runCatching { FinancialGoal.fromString(goalString) }.getOrNull()
        }

        if (migratedGoals.size == legacyGoals.size) {
            saveGoals(preferences, migratedGoals)
        }

        return migratedGoals.toMutableList()
    }

    fun saveGoals(preferences: SharedPreferences, goals: List<FinancialGoal>) {
        val json = serialize(goals)
        preferences.edit()
            .putString(GOALS_JSON_KEY, json)
            .remove(LEGACY_GOALS_KEY)
            .apply()
    }
}
