package com.example.appmobile.storage

import android.content.SharedPreferences
import com.example.appmobile.FinancialGoal
import com.example.appmobile.GoalCurrency
import com.example.appmobile.RecentDeposit
import com.example.appmobile.RecentDepositType
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale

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
                .put("title", goal.title)
                .put("description", goal.description)
                .put("savedAmount", goal.savedAmount)
                .put("targetAmount", goal.targetAmount)
                .put("progress", goal.progress)
                .put("dailyContribution", goal.dailyContribution)
                .put("expectedDate", goal.expectedDate)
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

        val goals = mutableListOf<FinancialGoal>()
        val legacyDateFormat = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).apply {
            isLenient = false
        }
        val jsonArray = try {
            JSONArray(json)
        } catch (exception: JSONException) {
            return mutableListOf()
        }
        for (index in 0 until jsonArray.length()) {
            val jsonObject = jsonArray.optJSONObject(index) ?: continue
            val currencyCode = jsonObject.optString("currencyCode", GoalCurrency.UAH.code)
            val deposits = mutableListOf<RecentDeposit>()
            val depositsArray = jsonObject.optJSONArray("recentDeposits")
            val goalDailyContribution = jsonObject.optInt("dailyContribution")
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
                    val depositAmount = depositObject.optInt("amount")
                    val storedType = if (depositObject.has("type")) {
                        RecentDepositType.fromStorageValue(depositObject.optString("type"))
                    } else if (goalDailyContribution > 0 && depositAmount == goalDailyContribution) {
                        RecentDepositType.DAILY
                    } else {
                        RecentDepositType.EXTRA
                    }

                    deposits.add(
                        RecentDeposit(
                            title = depositObject.optString("title"),
                            amount = depositAmount,
                            date = depositObject.optString("date"),
                            createdAt = createdAt,
                            currencyCode = depositObject.optString("currencyCode", currencyCode),
                            type = storedType
                        )
                    )
                }
            }

            goals.add(
                FinancialGoal(
                    title = jsonObject.optString("title"),
                    description = jsonObject.optString("description"),
                    savedAmount = jsonObject.optInt("savedAmount"),
                    targetAmount = jsonObject.optInt("targetAmount"),
                    progress = jsonObject.optInt("progress"),
                    dailyContribution = jsonObject.optInt("dailyContribution"),
                    expectedDate = jsonObject.optString("expectedDate"),
                    currencyCode = currencyCode,
                    recentDeposits = deposits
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
