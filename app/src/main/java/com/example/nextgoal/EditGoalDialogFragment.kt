package com.example.nextgoal

import android.app.Dialog
import android.os.Build
import android.os.Bundle
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.os.bundleOf
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.DialogFragment
import com.example.nextgoal.databinding.DialogEditGoalBinding
import java.text.NumberFormat
import kotlin.math.roundToInt

class EditGoalDialogFragment : DialogFragment() {

    private lateinit var binding: DialogEditGoalBinding
    private lateinit var goal: FinancialGoal
    private lateinit var selectedCurrency: GoalCurrency
    private val currencyFormatter: NumberFormat = NumberFormat.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        goal = readGoalArgument()
        selectedCurrency = goal.currency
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
        setupCurrencySelector()
        updateCurrencyUi()

        setupHeader()
        setupProgressPreview()
        setupInputListeners()

        binding.saveButton.setOnClickListener {
            clearValidationErrors()
            val goalTitle = binding.goalTitleInput.text.toString().trim()
            val goalDescription = binding.goalDescriptionInput.text.toString()
            val currentAmountText = binding.currentAmountInput.text.toString()
            val targetAmountText = binding.goalAmountInput.text.toString()
            val dailyContributionText = binding.dailyContributionInput.text.toString()

            val currentAmount = currentAmountText.parseAmount()
            val targetAmount = targetAmountText.parseAmount()
            val dailyContribution = dailyContributionText.parseAmount()

            val numericInputs = listOf(
                currentAmountText to currentAmount,
                targetAmountText to targetAmount,
                dailyContributionText to dailyContribution
            )

            val hasEmptyNumericInput = numericInputs.any { (text, _) -> text.trim().isEmpty() }
            val hasInvalidNumericInput = numericInputs.any { (text, value) ->
                text.trim().isNotEmpty() && value == null
            }
            val hasNegativeNumericInput = listOf(currentAmount, targetAmount, dailyContribution)
                .any { it != null && it < 0 }
            val hasNonPositiveRequiredInput = listOf(targetAmount, dailyContribution)
                .any { it != null && it <= 0 }

            if (goalTitle.isNotBlank() && !hasEmptyNumericInput && !hasInvalidNumericInput &&
                currentAmount != null && targetAmount != null && dailyContribution != null &&
                !hasNegativeNumericInput && !hasNonPositiveRequiredInput
            ) {
                val newSavedAmount = currentAmount
                val newTargetAmount = targetAmount
                val newDailyContribution = dailyContribution
                val newProgress = calculateProgress(newSavedAmount, newTargetAmount)

                val updatedGoal = FinancialGoal(
                    id = goal.id,
                    title = goalTitle,
                    description = goalDescription,
                    savedAmount = newSavedAmount,
                    targetAmount = newTargetAmount,
                    progress = newProgress,
                    dailyContribution = newDailyContribution,
                    expectedDate = goal.expectedDate,  // Очікувана дата не змінюється
                    currencyCode = selectedCurrency.code,
                    recentDeposits = goal.recentDeposits.map {
                        it.copy(currencyCode = selectedCurrency.code)
                    }.toMutableList()
                )

                parentFragmentManager.setFragmentResult(
                    REQUEST_KEY,
                    bundleOf(RESULT_UPDATED_GOAL to updatedGoal)
                )
                dismiss()
            } else {
                showValidationErrors(goalTitle, targetAmount, dailyContribution, currentAmount)
                Toast.makeText(
                    requireContext(),
                    getString(R.string.add_goal_validation_error_toast),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        binding.deleteButton.setOnClickListener {
            confirmDeletion()
        }

        return dialog
    }

    private fun setupHeader() {
        binding.closeButton.setOnClickListener { dismiss() }
    }

    private fun setupCurrencySelector() {
        val currencies = GoalCurrency.all().toList()
        val displayNames = currencies.map { it.displayName(requireContext()) }
        val adapter = ArrayAdapter(requireContext(), R.layout.item_currency_dropdown, displayNames)
        adapter.setDropDownViewResource(R.layout.item_currency_dropdown)
        binding.currencyDropdown.setAdapter(adapter)

        val initialIndex = currencies.indexOfFirst { it == selectedCurrency }.takeIf { it >= 0 } ?: 0
        binding.currencyDropdown.setText(displayNames[initialIndex], false)

        binding.currencyDropdown.setOnItemClickListener { _, _, position, _ ->
            selectedCurrency = currencies[position]
            updateCurrencyUi()
            updateProgressPreview()
        }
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
        val targetAmount = binding.goalAmountInput.text.toString().parseAmount()?.coerceAtLeast(0) ?: 0
        val savedAmount = binding.currentAmountInput.text.toString().parseAmount()?.coerceAtLeast(0) ?: 0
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
            getString(R.string.edit_goal_progress_summary, formatted, selectedCurrency.shortLabel)
        } else {
            getString(R.string.edit_goal_progress_empty)
        }

        binding.goalProgressSummary.text = summaryText
    }

    private fun updateCurrencyUi() {
        binding.currentAmountInputLayout.suffixText = selectedCurrency.shortLabel
        binding.dailyContributionInputLayout.suffixText =
            getString(R.string.edit_goal_daily_suffix, selectedCurrency.shortLabel)
        binding.goalAmountInputLayout.prefixText = selectedCurrency.shortLabel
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

    private fun clearValidationErrors() {
        binding.goalTitleInput.error = null
        binding.goalAmountInput.error = null
        binding.dailyContributionInputLayout.error = null
        binding.currentAmountInputLayout.error = null
    }

    private fun showValidationErrors(
        goalTitle: String,
        targetAmount: Int?,
        dailyContribution: Int?,
        currentAmount: Int?
    ) {
        binding.goalTitleInput.error = if (goalTitle.isBlank()) {
            getString(R.string.add_goal_validation_error_toast)
        } else {
            null
        }
        binding.goalAmountInput.error = if (targetAmount == null || targetAmount <= 0) {
            getString(R.string.add_goal_validation_error_toast)
        } else {
            null
        }
        binding.dailyContributionInputLayout.error = if (dailyContribution == null || dailyContribution <= 0) {
            getString(R.string.add_goal_validation_error_toast)
        } else {
            null
        }
        binding.currentAmountInputLayout.error = if (currentAmount == null || currentAmount < 0) {
            getString(R.string.add_goal_validation_error_toast)
        } else {
            null
        }
    }

    private fun String.parseAmount(): Int? {
        val sanitized = trim().replace("[\\s,._'\u00A0\u202F\u2009\u200A\u2007\u2060\uFEFF]".toRegex(), "")
        if (sanitized.isEmpty()) {
            return null
        }
        return sanitized.toIntOrNull()
    }

    private fun confirmDeletion() {
        AlertDialog.Builder(requireContext())
            .setTitle(getString(R.string.detail_delete_goal_title))
            .setMessage(getString(R.string.detail_delete_goal_message))
            .setPositiveButton(getString(R.string.detail_delete_goal_confirm)) { _, _ ->
                parentFragmentManager.setFragmentResult(
                    REQUEST_KEY,
                    bundleOf(RESULT_DELETED_GOAL to true)
                )
                dismiss()
            }
            .setNegativeButton(getString(R.string.action_cancel), null)
            .show()
    }

    companion object {
        private const val ARG_GOAL = "arg_goal"
        const val REQUEST_KEY = "edit_goal_request"
        const val RESULT_UPDATED_GOAL = "result_updated_goal"
        const val RESULT_DELETED_GOAL = "result_deleted_goal"

        fun newInstance(goal: FinancialGoal): EditGoalDialogFragment {
            return EditGoalDialogFragment().apply {
                arguments = bundleOf(ARG_GOAL to goal)
            }
        }
    }
}
