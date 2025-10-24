package com.example.appmobile

import android.content.Intent
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.appmobile.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var goalAdapter: GoalAdapter
    private val goals = mutableListOf<FinancialGoal>()

    private val addGoalLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                val newGoal = result.data?.getSerializableExtra("newGoal") as? FinancialGoal
                newGoal?.let {
                    goals.add(it)
                    goalAdapter.notifyItemInserted(goals.size - 1)
                    saveGoals()  // Зберігаємо нову ціль в SharedPreferences
                    updateSummaryData()  // Оновлюємо загальні дані
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.goalsList.layoutManager = LinearLayoutManager(this)
        goalAdapter = GoalAdapter(goals) { goal ->
            startActivity(
                Intent(this, GoalDetailActivity::class.java)
                    .putExtra("goal", goal)
            )
        }
        binding.goalsList.adapter = goalAdapter

        // Зчитуємо збережені цілі при запуску
        loadGoals()

        binding.fab.setOnClickListener {
            addGoalLauncher.launch(Intent(this, AddGoalActivity::class.java))
        }

        // Оновлюємо загальні дані (якщо цілі вже є)
        updateSummaryData()
    }

    private fun loadGoals() {
        val sharedPreferences = getSharedPreferences("goal_prefs", MODE_PRIVATE)
        val goalsSet = sharedPreferences.getStringSet("goals", mutableSetOf())

        // Якщо є збережені цілі, додаємо їх в список
        goalsSet?.forEach { goalString ->
            val goal = FinancialGoal.fromString(goalString)  // Створюємо об'єкт FinancialGoal з рядка
            goals.add(goal)
        }
        goalAdapter.notifyDataSetChanged()
    }

    private fun saveGoals() {
        val sharedPreferences = getSharedPreferences("goal_prefs", MODE_PRIVATE)
        val editor = sharedPreferences.edit()
        val goalsSet = goals.map { it.toString() }.toSet()  // Перетворюємо цілі в рядки
        editor.putStringSet("goals", goalsSet)
        editor.apply()
    }

    private fun updateSummaryData() {
        var totalSavings = 0
        var dailySavings = 0

        goals.forEach { goal ->
            totalSavings += goal.savedAmount
            dailySavings += goal.dailyContribution
        }

        // Оновлюємо значення в UI
        binding.totalSavings.text = "$totalSavings грн"
        binding.dailySavings.text = "$dailySavings грн щодня"
    }
}
