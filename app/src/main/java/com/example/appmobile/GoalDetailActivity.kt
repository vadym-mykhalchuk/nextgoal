package com.example.appmobile

import android.os.Bundle
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.appmobile.databinding.GoalDetailActivityBinding
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

class GoalDetailActivity : AppCompatActivity() {

    private lateinit var binding: GoalDetailActivityBinding
    private var goal: FinancialGoal? = null
    private var previousGoalState: String? = null

    private val numberFormatter = DecimalFormat("#,###").apply {
        decimalFormatSymbols = DecimalFormatSymbols().apply {
            groupingSeparator = ' '
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = GoalDetailActivityBinding.inflate(layoutInflater)
        setContentView(binding.root)

        goal = intent.getSerializableExtra("goal") as FinancialGoal
        previousGoalState = goal?.toString()

        renderGoalDetails()

        binding.closeButton.setOnClickListener { finish() }

        binding.editGoal.setOnClickListener {
            showEditGoalDialog()
        }

        binding.addContribution.setOnClickListener {
            showContributionDialog()
        }
    }

    private fun renderGoalDetails() {
        goal?.let {
            val progress = if (it.targetAmount > 0) {
                ((it.savedAmount.toDouble() / it.targetAmount.toDouble()) * 100).roundToInt().coerceIn(0, 100)
            } else {
                0
            }
            it.progress = progress
            val remainingAmount = max(it.targetAmount - it.savedAmount, 0)
            val daysRemaining = if (it.dailyContribution > 0) {
                ceil(remainingAmount.toDouble() / it.dailyContribution.toDouble()).toInt()
            } else {
                0
            }

            binding.goalName.text = it.title
            val description = it.description.trim()
            binding.goalSubtitle.text = if (description.isNotEmpty()) {
                description
            } else {
                getString(R.string.goal_target_label) + " ${it.expectedDate}"
            }
            binding.goalProgressPercent.text = "$progress%"
            binding.goalProgressBar.setProgressCompat(progress, true)
            binding.goalProgress.text = getString(
                R.string.detail_saved_target,
                formatNumber(it.savedAmount),
                formatNumber(it.targetAmount)
            )
            binding.goalRemaining.text = "${formatNumber(remainingAmount)} грн"
            binding.goalDays.text = if (it.dailyContribution > 0) daysRemaining.toString() else "—"
            binding.dailyContribution.text = "${formatNumber(it.dailyContribution)} грн"
            binding.goalDate.text = it.expectedDate

            binding.recentEntryOneAmount.text = "+${formatNumber(it.dailyContribution)} грн"
            binding.recentEntryTwoAmount.text = "+${formatNumber(it.dailyContribution)} грн"
            binding.recentEntryThreeAmount.text = "+${formatNumber(it.dailyContribution * 2)} грн"
        }
    }

    private fun showContributionDialog() {
        val defaultContribution = formatNumber(goal?.dailyContribution ?: 0)
        val options = arrayOf("Щоденний внесок: $defaultContribution грн", "Ввести суму вручну")
        val builder = AlertDialog.Builder(this)
            .setTitle("Вибір внеску")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> {
                        addContribution(goal?.dailyContribution ?: 0)
                    }
                    1 -> {
                        showCustomContributionDialog()
                    }
                }
            }
        builder.show()
    }

    private fun showCustomContributionDialog() {
        val input = EditText(this)
        input.hint = "Введіть суму"
        input.inputType = android.text.InputType.TYPE_CLASS_NUMBER

        val builder = AlertDialog.Builder(this)
            .setTitle("Введіть суму поповнення")
            .setView(input)
            .setPositiveButton("OK") { _, _ ->
                val contributionAmount = input.text.toString().toIntOrNull()
                if (contributionAmount != null && contributionAmount > 0) {
                    addContribution(contributionAmount)
                } else {
                    showError("Невірна сума")
                }
            }
            .setNegativeButton("Скасувати", null)
        builder.show()
    }

    private fun addContribution(amount: Int) {
        goal?.let {
            it.savedAmount += amount
            it.progress = if (it.targetAmount > 0) {
                ((it.savedAmount.toDouble() / it.targetAmount.toDouble()) * 100).roundToInt().coerceIn(0, 100)
            } else {
                0
            }

            renderGoalDetails()
            saveGoalToPreferences()
        }
    }

    private fun saveGoalToPreferences() {
        val sharedPreferences = getSharedPreferences("goal_prefs", MODE_PRIVATE)
        val goalsSet =
            sharedPreferences.getStringSet("goals", mutableSetOf())?.toMutableSet() ?: mutableSetOf()

        val updatedGoalString = goal?.toString() ?: return

        previousGoalState?.let { goalsSet.remove(it) }
        goalsSet.add(updatedGoalString)

        sharedPreferences.edit()
            .putStringSet("goals", goalsSet)
            .apply()

        previousGoalState = updatedGoalString
    }

    private fun showEditGoalDialog() {
        val editGoalDialog = EditGoalDialogFragment(goal!!) { updatedGoal ->
            goal = updatedGoal
            renderGoalDetails()
            saveGoalToPreferences()
            Toast.makeText(this, "Ціль оновлена", Toast.LENGTH_SHORT).show()
        }
        editGoalDialog.show(supportFragmentManager, "editGoalDialog")
    }

    private fun showError(message: String) {
        val builder = AlertDialog.Builder(this)
            .setTitle("Помилка")
            .setMessage(message)
            .setPositiveButton("OK", null)
        builder.show()
    }

    private fun formatNumber(value: Int): String = numberFormatter.format(value)
}
