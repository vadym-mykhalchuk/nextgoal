package com.example.appmobile

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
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
        val progress = if (goal.targetAmount > 0) {
            ((goal.savedAmount.toDouble() / goal.targetAmount.toDouble()) * 100).roundToInt().coerceIn(0, 100)
        } else {
            0
        }
        goal.progress = progress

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
            holder.itemView.context.getString(R.string.goal_target_label) + " ${goal.expectedDate}"
        }
        holder.goalSubtitle.text = subtitle
        holder.goalProgressPercent.text = "$progress%"
        holder.goalProgressBar.setProgressCompat(progress, true)
        holder.goalAmount.text = "${formatCurrency(goal.savedAmount)} грн з ${formatCurrency(goal.targetAmount)} грн"
        holder.goalDailyContribution.text = "${formatCurrency(goal.dailyContribution)} грн"
        holder.goalDaysRemaining.text = if (goal.dailyContribution > 0) {
            "$daysLeft днів"
        } else {
            "—"
        }
        holder.goalSavedValue.text = "${formatCurrency(goal.savedAmount)} грн"
        holder.goalTargetValue.text = "${formatCurrency(goal.targetAmount)} грн"

        holder.itemView.setOnClickListener { onGoalClick(goal) }
    }

    override fun getItemCount(): Int = goals.size

    private fun formatCurrency(value: Int): String = numberFormatter.format(value)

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
