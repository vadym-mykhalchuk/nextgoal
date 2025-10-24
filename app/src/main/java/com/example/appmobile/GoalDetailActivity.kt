package com.example.appmobile

import android.os.Bundle
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.appmobile.databinding.GoalDetailActivityBinding

class GoalDetailActivity : AppCompatActivity() {

    private lateinit var binding: GoalDetailActivityBinding
    private var goal: FinancialGoal? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Ініціалізація ViewBinding
        binding = GoalDetailActivityBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Отримуємо переданий об'єкт
        goal = intent.getSerializableExtra("goal") as FinancialGoal

        // Відображаємо деталі мети
        goal?.let {
            binding.goalDetailTitle.text = it.title
            binding.goalProgressBar.progress = it.progress
            binding.goalProgress.text = "${it.savedAmount} / ${it.targetAmount} грн"
            binding.goalRemaining.text = "Залишилось: ${it.targetAmount - it.savedAmount} грн"
            binding.dailyContribution.text = "Щоденний внесок: ${it.dailyContribution} грн"
            binding.goalDate.text = "Очікувана дата досягнення: ${it.expectedDate}"

            // Динамічно оновлюємо значення для SummaryCard
            binding.totalSavings.text = "${it.savedAmount} грн"
            binding.dailySavings.text = "${it.dailyContribution} грн щодня"
        }

        // Кнопка для редагування мети
        binding.editGoal.setOnClickListener {
            showEditGoalDialog()
        }

        // Кнопка для поповнення
        binding.addContribution.setOnClickListener {
            showContributionDialog()
        }
    }

    // Вікно для поповнення
    private fun showContributionDialog() {
        val options = arrayOf("Щоденний внесок: ${goal?.dailyContribution} грн", "Ввести суму вручну")
        val builder = AlertDialog.Builder(this)
            .setTitle("Вибір внеску")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> {
                        addContribution(goal?.dailyContribution ?: 0)  // Вибір стандартного щоденного внеску
                    }
                    1 -> {
                        showCustomContributionDialog()  // Вибір власної суми
                    }
                }
            }
        builder.show()
    }

    // Вікно для введення власної суми внеску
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

    // Додавання внеску
    private fun addContribution(amount: Int) {
        goal?.let {
            it.savedAmount += amount
            it.progress = ((it.savedAmount.toDouble() / it.targetAmount.toDouble()) * 100).toInt()

            // Оновлюємо UI
            updateUI()
            saveGoalToPreferences()  // Зберігаємо оновлену ціль
        }
    }

    // Оновлення UI після редагування мети
    private fun updateUI() {
        goal?.let {
            binding.goalDetailTitle.text = it.title
            binding.goalProgressBar.progress = it.progress
            binding.goalProgress.text = "${it.savedAmount} / ${it.targetAmount} грн"
            binding.goalRemaining.text = "Залишилось: ${it.targetAmount - it.savedAmount} грн"
            binding.dailyContribution.text = "Щоденний внесок: ${it.dailyContribution} грн"
            binding.goalDate.text = "Очікувана дата досягнення: ${it.expectedDate}"
            binding.totalSavings.text = "${it.savedAmount} грн"
            binding.dailySavings.text = "${it.dailyContribution}"
        }
    }

    // Зберігаємо оновлену мету в SharedPreferences
    private fun saveGoalToPreferences() {
        val sharedPreferences = getSharedPreferences("goal_prefs", MODE_PRIVATE)
        val editor = sharedPreferences.edit()

        goal?.let {
            editor.putString("goalTitle", it.title)
            editor.putInt("currentAmount", it.savedAmount)
            editor.putInt("targetAmount", it.targetAmount)
            editor.putInt("dailyContribution", it.dailyContribution)
            editor.putString("goalDate", it.expectedDate)
            editor.apply()
        }
    }

    // Вікно для редагування мети
    private fun showEditGoalDialog() {
        val editGoalDialog = EditGoalDialogFragment(goal!!) { updatedGoal ->
            goal = updatedGoal // Оновлюємо ціль після редагування
            updateUI()
            saveGoalToPreferences()  // Зберігаємо оновлену ціль
            Toast.makeText(this, "Ціль оновлена", Toast.LENGTH_SHORT).show()
        }
        editGoalDialog.show(supportFragmentManager, "editGoalDialog")
    }

    // Функція для виведення помилки
    private fun showError(message: String) {
        val builder = AlertDialog.Builder(this)
            .setTitle("Помилка")
            .setMessage(message)
            .setPositiveButton("OK", null)
        builder.show()
    }
}
