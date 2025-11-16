package com.example.nextgoal

import android.app.Activity
import android.content.Context
import android.widget.EditText
import com.example.nextgoal.storage.GoalStorage
import com.google.android.material.button.MaterialButton
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowToast

@RunWith(RobolectricTestRunner::class)
class AddGoalActivityTest {

    @Test
    fun saveGoal_withWhitespaceSeparatedNumbers_savesSuccessfully() {
        val controller = Robolectric.buildActivity(AddGoalActivity::class.java).setup()
        val activity = controller.get()

        val titleInput = activity.findViewById<EditText>(R.id.goalTitleInput)
        val descriptionInput = activity.findViewById<EditText>(R.id.goalDescriptionInput)
        val currentAmountInput = activity.findViewById<EditText>(R.id.currentAmountInput)
        val targetAmountInput = activity.findViewById<EditText>(R.id.targetAmountInput)
        val dailyContributionInput = activity.findViewById<EditText>(R.id.dailyContributionInput)
        val saveButton = activity.findViewById<MaterialButton>(R.id.saveGoalButton)

        titleInput.setText("   Нова ціль   ")
        descriptionInput.setText("Опис з пробілами")
        currentAmountInput.setText(" 1 000 ")
        targetAmountInput.setText(" 2 500 ")
        dailyContributionInput.setText(" 100 ")

        saveButton.performClick()

        val shadowActivity = shadowOf(activity)
        assertEquals(Activity.RESULT_OK, shadowActivity.resultCode)

        val resultGoal = shadowActivity.resultIntent?.getSerializableExtra("newGoal") as? FinancialGoal
        assertNotNull(resultGoal)
        resultGoal!!
        assertEquals("Нова ціль", resultGoal.title)
        assertEquals(1000, resultGoal.savedAmount)
        assertEquals(2500, resultGoal.targetAmount)
        assertEquals(100, resultGoal.dailyContribution)

        val preferences = activity.getSharedPreferences("goal_prefs", Context.MODE_PRIVATE)
        val storedGoals = GoalStorage.loadGoals(preferences)
        assertTrue(storedGoals.any { it.title == "Нова ціль" && it.savedAmount == 1000 && it.targetAmount == 2500 })

        assertEquals(activity.getString(R.string.add_goal_save_success_toast), ShadowToast.getTextOfLatestToast())
    }

    @Test
    fun saveGoal_withCommaSeparatedNumbers_savesSuccessfully() {
        val controller = Robolectric.buildActivity(AddGoalActivity::class.java).setup()
        val activity = controller.get()

        val titleInput = activity.findViewById<EditText>(R.id.goalTitleInput)
        val descriptionInput = activity.findViewById<EditText>(R.id.goalDescriptionInput)
        val currentAmountInput = activity.findViewById<EditText>(R.id.currentAmountInput)
        val targetAmountInput = activity.findViewById<EditText>(R.id.targetAmountInput)
        val dailyContributionInput = activity.findViewById<EditText>(R.id.dailyContributionInput)
        val saveButton = activity.findViewById<MaterialButton>(R.id.saveGoalButton)

        titleInput.setText("Коми в числах")
        descriptionInput.setText("Опис з комами")
        currentAmountInput.setText("1,000")
        targetAmountInput.setText("2,500")
        dailyContributionInput.setText("100")

        saveButton.performClick()

        val shadowActivity = shadowOf(activity)
        assertEquals(Activity.RESULT_OK, shadowActivity.resultCode)

        val resultGoal = shadowActivity.resultIntent?.getSerializableExtra("newGoal") as? FinancialGoal
        assertNotNull(resultGoal)
        resultGoal!!
        assertEquals("Коми в числах", resultGoal.title)
        assertEquals(1000, resultGoal.savedAmount)
        assertEquals(2500, resultGoal.targetAmount)
        assertEquals(100, resultGoal.dailyContribution)

        val preferences = activity.getSharedPreferences("goal_prefs", Context.MODE_PRIVATE)
        val storedGoals = GoalStorage.loadGoals(preferences)
        assertTrue(storedGoals.any { it.title == "Коми в числах" && it.savedAmount == 1000 && it.targetAmount == 2500 })

        assertEquals(activity.getString(R.string.add_goal_save_success_toast), ShadowToast.getTextOfLatestToast())
    }

    @Test
    fun saveGoal_withoutDescription_allowsCreation() {
        val controller = Robolectric.buildActivity(AddGoalActivity::class.java).setup()
        val activity = controller.get()

        val titleInput = activity.findViewById<EditText>(R.id.goalTitleInput)
        val descriptionInput = activity.findViewById<EditText>(R.id.goalDescriptionInput)
        val currentAmountInput = activity.findViewById<EditText>(R.id.currentAmountInput)
        val targetAmountInput = activity.findViewById<EditText>(R.id.targetAmountInput)
        val dailyContributionInput = activity.findViewById<EditText>(R.id.dailyContributionInput)
        val saveButton = activity.findViewById<MaterialButton>(R.id.saveGoalButton)

        titleInput.setText("Без опису")
        descriptionInput.setText("")
        currentAmountInput.setText("1000")
        targetAmountInput.setText("2500")
        dailyContributionInput.setText("100")

        saveButton.performClick()

        val shadowActivity = shadowOf(activity)
        assertEquals(Activity.RESULT_OK, shadowActivity.resultCode)

        val resultGoal = shadowActivity.resultIntent?.getSerializableExtra("newGoal") as? FinancialGoal
        assertNotNull(resultGoal)
        resultGoal!!
        assertEquals("", resultGoal.description)
    }
}
