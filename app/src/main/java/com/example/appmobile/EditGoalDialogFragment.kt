package com.example.appmobile

import android.app.Dialog
import android.os.Bundle
import android.widget.EditText
import android.widget.Button
import androidx.fragment.app.DialogFragment
import com.example.appmobile.databinding.DialogEditGoalBinding

class EditGoalDialogFragment(
    private val goal: FinancialGoal,
    private val onGoalUpdated: (FinancialGoal) -> Unit
) : DialogFragment() {

    private lateinit var binding: DialogEditGoalBinding

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        binding = DialogEditGoalBinding.inflate(layoutInflater)

        val dialog = Dialog(requireContext())
        dialog.setContentView(binding.root)

        // Встановлюємо початкові значення в поля вводу
        binding.goalTitleInput.setText(goal.title)
        binding.goalAmountInput.setText(goal.targetAmount.toString())
        binding.dailyContributionInput.setText(goal.dailyContribution.toString())
        binding.currentAmountInput.setText(goal.savedAmount.toString())

        binding.saveButton.setOnClickListener {
            // Оновлюємо ціль
            val updatedGoal = FinancialGoal(
                binding.goalTitleInput.text.toString(),
                binding.currentAmountInput.text.toString().toInt(),
                binding.goalAmountInput.text.toString().toInt(),
                goal.progress,  // Прогрес не змінюється при редагуванні
                binding.dailyContributionInput.text.toString().toInt(),
                goal.expectedDate  // Очікувана дата не змінюється
            )

            // Передаємо оновлену ціль назад
            onGoalUpdated(updatedGoal)
            dismiss()
        }

        return dialog
    }
}
