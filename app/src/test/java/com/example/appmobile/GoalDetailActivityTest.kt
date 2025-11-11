package com.example.appmobile

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowToast

@RunWith(RobolectricTestRunner::class)
class GoalDetailActivityTest {

    @Test
    fun addContribution_withZeroAmount_doesNotModifyGoalOrDeposits() {
        val initialSavedAmount = 500
        val goal = FinancialGoal(
            title = "Подорож",
            description = "Поїздка до Карпат",
            savedAmount = initialSavedAmount,
            targetAmount = 1000,
            progress = 50,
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
        val activityGoal = goalField.get(activity) as FinancialGoal

        val addContributionMethod = GoalDetailActivity::class.java.getDeclaredMethod(
            "addContribution",
            Int::class.javaPrimitiveType,
            RecentDepositType::class.java
        ).apply {
            isAccessible = true
        }

        addContributionMethod.invoke(activity, 0, RecentDepositType.EXTRA)

        assertEquals(initialSavedAmount, activityGoal.savedAmount)
        assertTrue(activityGoal.recentDeposits.isEmpty())
        assertEquals(
            activity.getString(R.string.detail_contribution_invalid_amount),
            ShadowToast.getTextOfLatestToast()
        )
    }
}
