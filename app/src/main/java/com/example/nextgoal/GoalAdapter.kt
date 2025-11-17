package com.example.nextgoal

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.progressindicator.LinearProgressIndicator
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

class GoalAdapter(
    private val goals: MutableList<FinancialGoal>,
    private val onGoalClick: (FinancialGoal) -> Unit
) : RecyclerView.Adapter<GoalAdapter.GoalViewHolder>() {

    private val numberFormatter = DecimalFormat("#,###").apply {
        decimalFormatSymbols = DecimalFormatSymbols().apply {
            groupingSeparator = ' '
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GoalViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.goal_card, parent, false)
        return GoalViewHolder(view)
    }

    override fun onBindViewHolder(holder: GoalViewHolder, position: Int) {
        val goal = goals[position]
        val currency = goal.currency
        val progress = if (goal.targetAmount > 0) {
            ((goal.savedAmount.toDouble() / goal.targetAmount.toDouble()) * 100).roundToInt().coerceIn(0, 100)
        } else {
            0
        }
        goal.progress = progress
        val isCompleted = goal.isCompleted()

        val remainingAmount = max(goal.targetAmount - goal.savedAmount, 0)
        val daysLeft = if (goal.dailyContribution > 0) {
            ceil(remainingAmount.toDouble() / goal.dailyContribution.toDouble()).toInt()
        } else {
            0
        }

        holder.goalTitle.text = goal.title
        val description = goal.description.trim()
        val subtitle = if (description.isNotEmpty()) {
            description
        } else {
            val formattedDate = formatExpectedDateForLocale(goal.expectedDate, holder.itemView.context.currentLocale())
            holder.itemView.context.getString(R.string.goal_target_label) + " $formattedDate"
        }
        holder.goalSubtitle.text = subtitle
        val context = holder.itemView.context
        holder.goalProgressPercent.text = if (isCompleted) {
            context.getString(R.string.goal_completed_checkmark)
        } else {
            context.getString(R.string.goal_progress_percent, progress)
        }
        holder.goalProgressPercent.setBackgroundResource(
            if (isCompleted) R.drawable.bg_progress_chip_completed else R.drawable.bg_progress_chip
        )
        holder.goalProgressPercent.setTextColor(
            ContextCompat.getColor(
                context,
                if (isCompleted) R.color.accent_green else R.color.bg_dark
            )
        )
        holder.goalProgressPercent.contentDescription = if (isCompleted) {
            context.getString(R.string.detail_goal_completed)
        } else {
            context.getString(R.string.goal_progress_percent, progress)
        }
        holder.goalProgressBar.setIndicatorColor(
            ContextCompat.getColor(
                context,
                if (isCompleted) R.color.accent_green else R.color.accent_yellow
            )
        )
        holder.goalProgressBar.setProgressCompat(progress, true)
        val savedFormatted = formatCurrency(goal.savedAmount, currency)
        val targetFormatted = formatCurrency(goal.targetAmount, currency)
        holder.goalAmount.text = context.getString(
            R.string.goal_amount_summary,
            savedFormatted,
            targetFormatted
        )
        holder.goalDailyContribution.text = formatCurrency(goal.dailyContribution, currency)
        holder.goalDaysRemaining.text = if (goal.dailyContribution > 0) {
            context.resources.getQuantityString(
                R.plurals.goal_days_remaining,
                daysLeft,
                daysLeft
            )
        } else {
            "—"
        }
        holder.goalSavedValue.text = savedFormatted
        holder.goalSavedValue.setTextColor(
            ContextCompat.getColor(
                context,
                if (isCompleted) R.color.accent_green else R.color.accent_yellow
            )
        )
        holder.goalTargetValue.text = targetFormatted

        holder.itemView.setOnClickListener { onGoalClick(goal) }
    }

    override fun getItemCount(): Int = goals.size

    private fun formatCurrency(value: Int, currency: GoalCurrency): String {
        val amount = numberFormatter.format(value)
        return "$amount ${currency.shortLabel}"
    }

    class GoalViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val goalTitle: TextView = itemView.findViewById(R.id.goalTitle)
        val goalSubtitle: TextView = itemView.findViewById(R.id.goalSubtitle)
        val goalProgressPercent: TextView = itemView.findViewById(R.id.goalProgressPercent)
        val goalAmount: TextView = itemView.findViewById(R.id.goalAmount)
        val goalDailyContribution: TextView = itemView.findViewById(R.id.goalDailyContribution)
        val goalDaysRemaining: TextView = itemView.findViewById(R.id.goalDaysRemaining)
        val goalSavedValue: TextView = itemView.findViewById(R.id.goalSavedValue)
        val goalTargetValue: TextView = itemView.findViewById(R.id.goalTargetValue)
        val goalProgressBar: LinearProgressIndicator = itemView.findViewById(R.id.goalProgressBar)
    }
}
