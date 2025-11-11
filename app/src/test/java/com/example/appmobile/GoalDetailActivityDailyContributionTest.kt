package com.example.appmobile

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class GoalDetailActivityDailyContributionTest {

    @Test
    fun addContribution_withDailyType_createsDailyRecentDeposit() {
        val goal = FinancialGoal(
            title = "Подорож",
            description = "Поїздка до Карпат",
            savedAmount = 0,
            targetAmount = 1000,
            progress = 0,
            dailyContribution = 100,
            expectedDate = "01.01.2030",
            recentDeposits = mutableListOf()
        )

        val context = ApplicationProvider.getApplicationContext<Context>()
        val intent = Intent(context, GoalDetailActivity::class.java).apply {
            putExtra("goal", goal)
        }

        val controller = Robolectric.buildActivity(GoalDetailActivity::class.java, intent).setup()
        val activity = controller.get()

        val goalField = GoalDetailActivity::class.java.getDeclaredField("goal").apply {
            isAccessible = true
        }

        val addContributionMethod = GoalDetailActivity::class.java.getDeclaredMethod(
            "addContribution",
            Int::class.javaPrimitiveType,
            RecentDepositType::class.java
        ).apply {
            isAccessible = true
        }

        val contributionAmount = 100
        addContributionMethod.invoke(activity, contributionAmount, RecentDepositType.DAILY)

        val activityGoal = goalField.get(activity) as FinancialGoal

        assertFalse(activityGoal.recentDeposits.isEmpty())
        val recentDeposit = activityGoal.recentDeposits.first()
        assertEquals(contributionAmount, recentDeposit.amount)
        assertEquals(RecentDepositType.DAILY, recentDeposit.type)
    }
}
