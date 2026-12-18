package com.nextgoal.app.storage

import android.content.SharedPreferences
import com.nextgoal.app.FinancialGoal
import com.nextgoal.app.GoalCurrency
import com.nextgoal.app.RecentDeposit
import com.nextgoal.app.RecentDepositType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class GoalStorageTest {

    @Test
    fun `deserialize returns empty list when json is invalid`() {
        val result = runCatching { GoalStorage.deserialize("not a json array") }

        assertTrue(result.isSuccess)
        assertTrue(result.getOrThrow().isEmpty())
    }

    @Test
    fun `serialize and deserialize goal with deposits`() {
        val deposits = mutableListOf(
            RecentDeposit(
                title = "Daily auto deposit",
                amount = 100,
                date = "2024-01-01",
                createdAt = 1704067200000,
                currencyCode = GoalCurrency.USD.code,
                type = RecentDepositType.DAILY
            ),
            RecentDeposit(
                title = "One-off",
                amount = 250,
                date = "2024-01-05",
                createdAt = 1704412800000,
                currencyCode = GoalCurrency.USD.code,
                type = RecentDepositType.EXTRA
            )
        )
        val goals = listOf(
            FinancialGoal(
                title = "Vacation",
                description = "Trip to mountains",
                savedAmount = 350,
                targetAmount = 1200,
                progress = 29,
                dailyContribution = 100,
                expectedDate = "2024-05-01",
                currencyCode = GoalCurrency.USD.code,
                recentDeposits = deposits
            )
        )

        val serialized = GoalStorage.serialize(goals)
        val restored = GoalStorage.deserialize(serialized)

        assertEquals(goals.size, restored.size)
        val restoredGoal = restored.single()
        assertEquals("Vacation", restoredGoal.title)
        assertEquals("Trip to mountains", restoredGoal.description)
        assertEquals(350, restoredGoal.savedAmount)
        assertEquals(1200, restoredGoal.targetAmount)
        assertEquals(29, restoredGoal.progress)
        assertEquals(100, restoredGoal.dailyContribution)
        assertEquals("2024-05-01", restoredGoal.expectedDate)
        assertEquals(GoalCurrency.USD.code, restoredGoal.currencyCode)
        assertEquals(2, restoredGoal.recentDeposits.size)
        assertEquals(RecentDepositType.DAILY, restoredGoal.recentDeposits[0].type)
        assertEquals(RecentDepositType.EXTRA, restoredGoal.recentDeposits[1].type)
    }

    @Test
    fun `loadGoals migrates legacy goals into json`() {
        val preferences = InMemorySharedPreferences()
        val legacyGoals = mutableSetOf(
            "Vacation|Trip to mountains|500|2000|25|50|2024-12-31|USD|goal-id-1",
            "Emergency Fund|Unexpected repairs|1000|3000|33|100|2025-06-01|UAH|goal-id-2"
        )
        preferences.edit()
            .putStringSet(GoalStorage.LEGACY_GOALS_KEY, legacyGoals)
            .apply()

        val migratedGoals = GoalStorage.loadGoals(preferences)

        assertEquals(legacyGoals.size, migratedGoals.size)

        val goalsById = migratedGoals.associateBy { it.id }
        val vacationGoal = goalsById["goal-id-1"]
        val emergencyGoal = goalsById["goal-id-2"]

        assertNotNull(vacationGoal)
        assertNotNull(emergencyGoal)

        vacationGoal!!.apply {
            assertEquals("Vacation", title)
            assertEquals("Trip to mountains", description)
            assertEquals(500, savedAmount)
            assertEquals(2000, targetAmount)
            assertEquals(25, progress)
            assertEquals(50, dailyContribution)
            assertEquals("2024-12-31", expectedDate)
            assertEquals("USD", currencyCode)
        }

        emergencyGoal!!.apply {
            assertEquals("Emergency Fund", title)
            assertEquals("Unexpected repairs", description)
            assertEquals(1000, savedAmount)
            assertEquals(3000, targetAmount)
            assertEquals(33, progress)
            assertEquals(100, dailyContribution)
            assertEquals("2025-06-01", expectedDate)
            assertEquals("UAH", currencyCode)
        }

        val storedJson = preferences.getString(GoalStorage.GOALS_JSON_KEY, null)
        assertNotNull(storedJson)

        val restored = GoalStorage.deserialize(storedJson)
        assertEquals(migratedGoals.size, restored.size)

        val restoredById = restored.associateBy { it.id }
        assertTrue(restoredById.keys.containsAll(goalsById.keys))

        val legacyAfterMigration = preferences.getStringSet(GoalStorage.LEGACY_GOALS_KEY, null)
        assertTrue(legacyAfterMigration.isNullOrEmpty())
    }
}

private class InMemorySharedPreferences : SharedPreferences {
    private val data = mutableMapOf<String, Any?>()

    override fun getAll(): MutableMap<String, *> = data.toMutableMap()

    override fun getString(key: String?, defValue: String?): String? {
        key ?: return defValue
        return data[key] as? String ?: defValue
    }

    override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? {
        key ?: return defValues
        val stored = data[key] as? Set<String>
        return stored?.toMutableSet() ?: defValues
    }

    override fun getInt(key: String?, defValue: Int): Int {
        key ?: return defValue
        return data[key] as? Int ?: defValue
    }

    override fun getLong(key: String?, defValue: Long): Long {
        key ?: return defValue
        return data[key] as? Long ?: defValue
    }

    override fun getFloat(key: String?, defValue: Float): Float {
        key ?: return defValue
        return data[key] as? Float ?: defValue
    }

    override fun getBoolean(key: String?, defValue: Boolean): Boolean {
        key ?: return defValue
        return data[key] as? Boolean ?: defValue
    }

    override fun contains(key: String?): Boolean {
        key ?: return false
        return data.containsKey(key)
    }

    override fun edit(): SharedPreferences.Editor = Editor()

    override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {
        // No-op for tests
    }

    override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {
        // No-op for tests
    }

    private inner class Editor : SharedPreferences.Editor {
        private val pending = mutableMapOf<String, Any?>()
        private val removals = mutableSetOf<String>()
        private var clearCalled = false

        override fun putString(key: String?, value: String?): SharedPreferences.Editor {
            if (key != null) {
                pending[key] = value
                removals.remove(key)
            }
            return this
        }

        override fun putStringSet(key: String?, values: MutableSet<String>?): SharedPreferences.Editor {
            if (key != null) {
                pending[key] = values?.toMutableSet()
                removals.remove(key)
            }
            return this
        }

        override fun putInt(key: String?, value: Int): SharedPreferences.Editor {
            if (key != null) {
                pending[key] = value
                removals.remove(key)
            }
            return this
        }

        override fun putLong(key: String?, value: Long): SharedPreferences.Editor {
            if (key != null) {
                pending[key] = value
                removals.remove(key)
            }
            return this
        }

        override fun putFloat(key: String?, value: Float): SharedPreferences.Editor {
            if (key != null) {
                pending[key] = value
                removals.remove(key)
            }
            return this
        }

        override fun putBoolean(key: String?, value: Boolean): SharedPreferences.Editor {
            if (key != null) {
                pending[key] = value
                removals.remove(key)
            }
            return this
        }

        override fun remove(key: String?): SharedPreferences.Editor {
            if (key != null) {
                removals.add(key)
                pending.remove(key)
            }
            return this
        }

        override fun clear(): SharedPreferences.Editor {
            clearCalled = true
            pending.clear()
            removals.clear()
            return this
        }

        override fun commit(): Boolean {
            if (clearCalled) {
                data.clear()
            }
            removals.forEach { data.remove(it) }
            pending.forEach { (key, value) ->
                if (value == null) {
                    data.remove(key)
                } else {
                    data[key] = value
                }
            }
            pending.clear()
            removals.clear()
            clearCalled = false
            return true
        }

        override fun apply() {
            commit()
        }
    }
}

