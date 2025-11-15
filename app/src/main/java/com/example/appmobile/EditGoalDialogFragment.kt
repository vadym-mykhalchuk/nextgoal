package com.example.appmobile

import android.app.Dialog
import android.os.Build
import android.os.Bundle
import android.view.ViewGroup
import android.view.WindowManager
import androidx.core.os.bundleOf
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.DialogFragment
import com.example.appmobile.databinding.DialogEditGoalBinding
import java.text.NumberFormat
import kotlin.math.roundToInt

class EditGoalDialogFragment : DialogFragment() {

    private lateinit var binding: DialogEditGoalBinding
    private lateinit var goal: FinancialGoal
    private lateinit var currency: GoalCurrency
    private val currencyFormatter: NumberFormat = NumberFormat.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        goal = readGoalArgument()
        currency = goal.currency
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        binding = DialogEditGoalBinding.inflate(layoutInflater)

        val dialog = Dialog(requireContext())
        dialog.setContentView(binding.root)
        dialog.window?.setLayout(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        dialog.window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            setDimAmount(0.75f)
        }

        // Встановлюємо початкові значення в поля вводу
        binding.goalTitleInput.setText(goal.title)
        binding.goalDescriptionInput.setText(goal.description)
        binding.goalAmountInput.setText(goal.targetAmount.toString())
        binding.dailyContributionInput.setText(goal.dailyContribution.toString())
        binding.currentAmountInput.setText(goal.savedAmount.toString())
        binding.currentAmountInputLayout.suffixText = currency.shortLabel
        binding.dailyContributionInputLayout.suffixText =
            getString(R.string.edit_goal_daily_suffix, currency.shortLabel)

        setupHeader()
        setupProgressPreview()
        setupInputListeners()

        binding.saveButton.setOnClickListener {
            // Оновлюємо ціль
            val newSavedAmount = binding.currentAmountInput.text.toString().toIntOrNull() ?: 0
            val newTargetAmount = binding.goalAmountInput.text.toString().toIntOrNull() ?: 0
            val newProgress = calculateProgress(newSavedAmount, newTargetAmount)

            val updatedGoal = FinancialGoal(
                id = goal.id,
                title = binding.goalTitleInput.text.toString(),
                description = binding.goalDescriptionInput.text.toString(),
                savedAmount = newSavedAmount,
                targetAmount = newTargetAmount,
                progress = newProgress,
                dailyContribution = binding.dailyContributionInput.text.toString().toIntOrNull() ?: 0,
                expectedDate = goal.expectedDate,  // Очікувана дата не змінюється
                currencyCode = goal.currencyCode,
                recentDeposits = goal.recentDeposits.map { it.copy() }.toMutableList()
            )

            // Передаємо оновлену ціль назад
            parentFragmentManager.setFragmentResult(
                REQUEST_KEY,
                bundleOf(RESULT_UPDATED_GOAL to updatedGoal)
            )
            dismiss()
        }

        return dialog
    }

    private fun setupHeader() {
        binding.closeButton.setOnClickListener { dismiss() }
    }

    private fun setupProgressPreview() {
        val initialProgress = calculateProgress(goal.savedAmount, goal.targetAmount)
        updateProgressUi(initialProgress, goal.targetAmount, goal.savedAmount)
    }

    private fun setupInputListeners() {
        binding.goalAmountInput.doAfterTextChanged { updateProgressPreview() }
        binding.currentAmountInput.doAfterTextChanged { updateProgressPreview() }
    }

    private fun updateProgressPreview() {
        val targetAmount = binding.goalAmountInput.text.toString().toIntOrNull() ?: 0
        val savedAmount = binding.currentAmountInput.text.toString().toIntOrNull() ?: 0
        val progress = calculateProgress(savedAmount, targetAmount)
        updateProgressUi(progress, targetAmount, savedAmount)
    }

    private fun calculateProgress(savedAmount: Int, targetAmount: Int): Int {
        if (targetAmount <= 0) return 0
        return ((savedAmount.toDouble() / targetAmount.toDouble()) * 100).roundToInt().coerceIn(0, 100)
    }

    private fun updateProgressUi(progress: Int, targetAmount: Int, savedAmount: Int) {
        binding.goalProgressIndicator.setProgressCompat(progress, false)
        binding.goalProgressValue.text = getString(R.string.goal_progress_percent, progress)

        val summaryText = if (targetAmount > 0) {
            val remaining = (targetAmount - savedAmount).coerceAtLeast(0)
            val formatted = currencyFormatter.format(remaining)
            getString(R.string.edit_goal_progress_summary, formatted, currency.shortLabel)
        } else {
            getString(R.string.edit_goal_progress_empty)
        }

        binding.goalProgressSummary.text = summaryText
    }

    private fun readGoalArgument(): FinancialGoal {
        val args = requireArguments()
        val goalFromArgs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            args.getSerializable(ARG_GOAL, FinancialGoal::class.java)
        } else {
            @Suppress("DEPRECATION")
            args.getSerializable(ARG_GOAL) as? FinancialGoal
        }

        return requireNotNull(goalFromArgs) { "FinancialGoal argument is required" }
    }

    companion object {
        private const val ARG_GOAL = "arg_goal"
        const val REQUEST_KEY = "edit_goal_request"
        const val RESULT_UPDATED_GOAL = "result_updated_goal"

        fun newInstance(goal: FinancialGoal): EditGoalDialogFragment {
            return EditGoalDialogFragment().apply {
                arguments = bundleOf(ARG_GOAL to goal)
            }
        }
    }
}
