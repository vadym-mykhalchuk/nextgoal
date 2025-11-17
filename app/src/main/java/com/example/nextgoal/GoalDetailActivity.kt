package com.example.nextgoal

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.nextgoal.databinding.GoalDetailActivityBinding
import com.example.nextgoal.storage.GoalStorage
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

class GoalDetailActivity : LocalizedActivity() {

    private lateinit var binding: GoalDetailActivityBinding
    private var goal: FinancialGoal? = null
    private var previousGoalState: FinancialGoal? = null
    private val recentDeposits = mutableListOf<RecentDeposit>()
    private lateinit var recentDepositsAdapter: RecentDepositAdapter

    private val numberFormatter = DecimalFormat("#,###").apply {
        decimalFormatSymbols = DecimalFormatSymbols().apply {
            groupingSeparator = ' '
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = GoalDetailActivityBinding.inflate(layoutInflater)
        setContentView(binding.root)

        goal = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getSerializableExtra("goal", FinancialGoal::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getSerializableExtra("goal") as? FinancialGoal
        }

        if (goal == null) {
            Toast.makeText(this, R.string.detail_goal_missing, Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        previousGoalState = goal?.deepCopy()

        setupRecentDepositsList()

        renderGoalDetails()

        binding.closeButton.setOnClickListener { finish() }

        binding.editGoal.setOnClickListener {
            showEditGoalDialog()
        }

        binding.deleteGoalButton.setOnClickListener {
            confirmDeleteGoal()
        }

        binding.addContribution.setOnClickListener {
            showContributionDialog()
        }
    }

    private fun setupRecentDepositsList() {
        recentDepositsAdapter = RecentDepositAdapter(recentDeposits)
        binding.recentTransactionsList.apply {
            layoutManager = LinearLayoutManager(this@GoalDetailActivity)
            adapter = recentDepositsAdapter
            isNestedScrollingEnabled = false
        }
    }

    private fun renderGoalDetails() {
        goal?.let {
            val currency = it.currency
            val progress = if (it.targetAmount > 0) {
                ((it.savedAmount.toDouble() / it.targetAmount.toDouble()) * 100).roundToInt().coerceIn(0, 100)
            } else {
                0
            }
            it.progress = progress
            val isCompleted = it.isCompleted()
            val remainingAmount = max(it.targetAmount - it.savedAmount, 0)
            val daysRemaining = if (it.dailyContribution > 0) {
                ceil(remainingAmount.toDouble() / it.dailyContribution.toDouble()).toInt()
            } else {
                0
            }

            binding.goalName.text = it.title
            val description = it.description.trim()
            val formattedExpectedDate = formatExpectedDateForLocale(it.expectedDate, currentLocale())
            binding.goalSubtitle.text = if (description.isNotEmpty()) {
                description
            } else {
                getString(R.string.goal_target_label) + " $formattedExpectedDate"
            }
            binding.goalProgressPercent.text = if (isCompleted) {
                getString(R.string.goal_completed_checkmark)
            } else {
                getString(R.string.goal_progress_percent, progress)
            }
            binding.goalProgressPercent.setBackgroundResource(
                if (isCompleted) R.drawable.bg_progress_chip_completed else R.drawable.bg_progress_chip
            )
            binding.goalProgressPercent.setTextColor(
                ContextCompat.getColor(
                    this,
                    if (isCompleted) R.color.accent_green else R.color.bg_dark
                )
            )
            binding.goalProgressPercent.contentDescription = if (isCompleted) {
                getString(R.string.detail_goal_completed)
            } else {
                getString(R.string.goal_progress_percent, progress)
            }
            binding.goalProgressBar.setIndicatorColor(
                ContextCompat.getColor(
                    this,
                    if (isCompleted) R.color.accent_green else R.color.accent_yellow
                )
            )
            binding.goalProgressBar.setProgressCompat(progress, true)
            binding.goalProgress.text = getString(
                R.string.detail_saved_target,
                formatNumber(it.savedAmount),
                formatNumber(it.targetAmount),
                currency.shortLabel
            )
            binding.goalRemaining.text = getString(
                R.string.detail_amount_with_currency,
                formatNumber(remainingAmount),
                currency.shortLabel
            )
            binding.goalDays.text = if (it.dailyContribution > 0) daysRemaining.toString() else "—"
            binding.dailyContribution.text = getString(
                R.string.detail_amount_with_currency,
                formatNumber(it.dailyContribution),
                currency.shortLabel
            )
            binding.goalDate.text = formattedExpectedDate
            binding.goalProgress.setTextColor(
                ContextCompat.getColor(
                    this,
                    if (isCompleted) R.color.accent_green else R.color.accent_yellow
                )
            )
            binding.addContribution.apply {
                val tintColor = if (isCompleted) {
                    ContextCompat.getColor(this@GoalDetailActivity, R.color.chip_surface)
                } else {
                    ContextCompat.getColor(this@GoalDetailActivity, R.color.accent_yellow)
                }
                backgroundTintList = ColorStateList.valueOf(tintColor)
                isEnabled = !isCompleted
                alpha = if (isCompleted) 0.6f else 1f
                text = if (isCompleted) {
                    getString(R.string.detail_goal_completed)
                } else {
                    getString(R.string.detail_add_funds)
                }
                setTextColor(
                    ContextCompat.getColor(
                        this@GoalDetailActivity,
                        if (isCompleted) R.color.text_secondary else R.color.bg_dark
                    )
                )
            }

            binding.deleteGoalButton.apply {
                visibility = if (isCompleted) View.VISIBLE else View.GONE
                isEnabled = true
            }

            recentDeposits.clear()
            recentDeposits.addAll(it.recentDeposits)
            recentDepositsAdapter.notifyDataSetChanged()
            val hasDeposits = recentDeposits.isNotEmpty()
            binding.recentTransactionsList.visibility = if (hasDeposits) View.VISIBLE else View.GONE
            binding.recentTransactionsEmptyState.visibility = if (hasDeposits) View.GONE else View.VISIBLE
        }
    }

    private fun showContributionDialog() {
        val currentGoal = goal
        if (currentGoal?.isCompleted() == true) {
            Toast.makeText(this, getString(R.string.detail_goal_completed_message), Toast.LENGTH_SHORT).show()
            return
        }
        if (currentGoal == null) {
            return
        }

        val defaultContributionAmount = currentGoal.dailyContribution
        val hasDefaultContribution = defaultContributionAmount > 0
        val currency = currentGoal.currency

        val options = mutableListOf<String>()
        if (hasDefaultContribution) {
            val defaultContribution = formatNumber(defaultContributionAmount)
            options.add(
                getString(
                    R.string.detail_contribution_option,
                    defaultContribution,
                    currency.shortLabel
                )
            )
        } else {
            options.add(getString(R.string.detail_contribution_option_unavailable))
        }
        options.add(getString(R.string.detail_contribution_custom_option))

        val builder = AlertDialog.Builder(this)
            .setTitle(getString(R.string.detail_contribution_dialog_title))
            .setItems(options.toTypedArray()) { _, which ->
                when (which) {
                    0 -> {
                        if (hasDefaultContribution) {
                            addContribution(defaultContributionAmount, RecentDepositType.DAILY)
                        } else {
                            Toast.makeText(
                                this,
                                getString(R.string.detail_contribution_invalid_amount),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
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
        input.hint = getString(R.string.detail_contribution_custom_hint)
        input.inputType = android.text.InputType.TYPE_CLASS_NUMBER

        val builder = AlertDialog.Builder(this)
            .setTitle(getString(R.string.detail_contribution_custom_title))
            .setView(input)
            .setPositiveButton(getString(R.string.action_ok)) { _, _ ->
                val contributionAmount = input.text.toString().trim().toIntOrNull()
                if (contributionAmount != null && contributionAmount > 0) {
                    addContribution(contributionAmount, RecentDepositType.EXTRA)
                } else {
                    showError(getString(R.string.detail_contribution_custom_invalid_amount))
                }
            }
            .setNegativeButton(getString(R.string.action_cancel), null)
        builder.show()
    }

    private fun addContribution(amount: Int, depositType: RecentDepositType = RecentDepositType.EXTRA) {
        if (amount <= 0) {
            Toast.makeText(this, getString(R.string.detail_contribution_invalid_amount), Toast.LENGTH_SHORT).show()
            return
        }
        goal?.let {
            if (it.isCompleted()) {
                Toast.makeText(this, getString(R.string.detail_goal_completed_message), Toast.LENGTH_SHORT).show()
                return
            }
            val sharedPreferences = getSharedPreferences("goal_prefs", MODE_PRIVATE)
            val goalsBefore = GoalStorage.loadGoals(sharedPreferences)
            val previousUnlockState = MapUnlockManager.calculateUnlockState(this, goalsBefore)
            it.savedAmount += amount
            it.progress = if (it.targetAmount > 0) {
                ((it.savedAmount.toDouble() / it.targetAmount.toDouble()) * 100).roundToInt().coerceIn(0, 100)
            } else {
                0
            }

            val dateFormat = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
            val newDeposit = RecentDeposit(
                title = getString(R.string.detail_recent_deposit_title),
                amount = amount,
                date = dateFormat.format(Date()),
                createdAt = System.currentTimeMillis(),
                currencyCode = it.currencyCode,
                type = depositType
            )
            it.recentDeposits.add(0, newDeposit)

            renderGoalDetails()
            saveGoalToPreferences()
            recentDepositsAdapter.notifyDataSetChanged()

            val updatedGoals = GoalStorage.loadGoals(sharedPreferences)
            val newUnlockState = MapUnlockManager.calculateUnlockState(this, updatedGoals)
            val newlyUnlockedCountry = MapUnlockManager.findNewlyUnlockedCountry(previousUnlockState, newUnlockState)
            if (newlyUnlockedCountry != null) {
                showCountryUnlockedDialog(newlyUnlockedCountry)
            }

            DailyContributionReminderNotifier.updateReminderNotification(this)
        }
    }

    private fun saveGoalToPreferences() {
        val currentGoal = goal ?: return
        val sharedPreferences = getSharedPreferences("goal_prefs", MODE_PRIVATE)
        val goalsList = GoalStorage.loadGoals(sharedPreferences)

        val indexToUpdate = previousGoalState?.let { previous ->
            goalsList.indexOfFirst { it.id == previous.id }
        } ?: goalsList.indexOfFirst { it.id == currentGoal.id }

        if (indexToUpdate >= 0) {
            goalsList[indexToUpdate] = currentGoal
        } else {
            goalsList.add(currentGoal)
        }

        GoalStorage.saveGoals(sharedPreferences, goalsList)

        previousGoalState = currentGoal.deepCopy()
    }

    private fun showEditGoalDialog() {
        val currentGoal = goal ?: return

        supportFragmentManager.setFragmentResultListener(
            EditGoalDialogFragment.REQUEST_KEY,
            this
        ) { _, bundle ->
            val updatedGoal = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                bundle.getSerializable(
                    EditGoalDialogFragment.RESULT_UPDATED_GOAL,
                    FinancialGoal::class.java
                )
            } else {
                @Suppress("DEPRECATION")
                bundle.getSerializable(EditGoalDialogFragment.RESULT_UPDATED_GOAL) as? FinancialGoal
            }

            val isDeleted = bundle.getBoolean(EditGoalDialogFragment.RESULT_DELETED_GOAL, false)

            when {
                isDeleted -> {
                    deleteGoal()
                }
                updatedGoal != null -> {
                    goal = updatedGoal
                    renderGoalDetails()
                    saveGoalToPreferences()
                    Toast.makeText(this, getString(R.string.detail_goal_updated), Toast.LENGTH_SHORT).show()
                }
            }

            supportFragmentManager.clearFragmentResultListener(EditGoalDialogFragment.REQUEST_KEY)
        }

        EditGoalDialogFragment.newInstance(currentGoal)
            .show(supportFragmentManager, "editGoalDialog")
    }

    private fun confirmDeleteGoal() {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.detail_delete_goal_title))
            .setMessage(getString(R.string.detail_delete_goal_message))
            .setPositiveButton(getString(R.string.detail_delete_goal_confirm)) { _, _ ->
                deleteGoal()
            }
            .setNegativeButton(getString(R.string.action_cancel), null)
            .show()
    }

    private fun deleteGoal() {
        val currentGoal = goal ?: return
        val sharedPreferences = getSharedPreferences("goal_prefs", MODE_PRIVATE)
        val goalsList = GoalStorage.loadGoals(sharedPreferences)
        val removed = goalsList.removeAll { it.id == currentGoal.id }
        if (removed) {
            GoalStorage.saveGoals(sharedPreferences, goalsList)
            Toast.makeText(this, getString(R.string.detail_goal_deleted), Toast.LENGTH_SHORT).show()
        }
        finish()
    }

    private fun showError(message: String) {
        val builder = AlertDialog.Builder(this)
            .setTitle(getString(R.string.dialog_error_title))
            .setMessage(message)
            .setPositiveButton(getString(R.string.action_ok), null)
        builder.show()
    }

    private fun showCountryUnlockedDialog(countryCode: String) {
        val countryName = MapCountryDefinitions.getCountryDisplayName(this, countryCode)
        AlertDialog.Builder(this)
            .setTitle(R.string.goal_country_unlocked_title)
            .setMessage(getString(R.string.goal_country_unlocked_message, countryName))
            .setPositiveButton(R.string.goal_country_unlocked_action) { _, _ ->
                openMapForCountry(countryCode)
            }
            .setNegativeButton(R.string.action_close, null)
            .show()
    }

    private fun openMapForCountry(countryCode: String) {
        val intent = Intent(this, MapActivity::class.java)
            .putExtra(MapUnlockManager.EXTRA_HIGHLIGHT_COUNTRY, countryCode.uppercase(Locale.ROOT))
        startActivity(intent)
    }

    private fun formatNumber(value: Int): String = numberFormatter.format(value)
}
