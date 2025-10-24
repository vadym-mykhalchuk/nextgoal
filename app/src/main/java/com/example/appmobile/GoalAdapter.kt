package com.example.appmobile

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class GoalAdapter(
    private val goals: MutableList<FinancialGoal>,
    private val onGoalClick: (FinancialGoal) -> Unit
) : RecyclerView.Adapter<GoalAdapter.GoalViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GoalViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.goal_card, parent, false)
        return GoalViewHolder(view)
    }

    override fun onBindViewHolder(holder: GoalViewHolder, position: Int) {
        val goal = goals[position]
        holder.goalTitle.text = goal.title
        holder.goalAmount.text = "${goal.savedAmount} / ${goal.targetAmount} грн"
        holder.goalProgressBar.progress = goal.progress
        holder.itemView.setOnClickListener { onGoalClick(goal) }
    }

    override fun getItemCount(): Int = goals.size

    class GoalViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val goalTitle: TextView = itemView.findViewById(R.id.goalTitle)
        val goalAmount: TextView = itemView.findViewById(R.id.goalAmount)
        val goalProgressBar: ProgressBar = itemView.findViewById(R.id.goalProgressBar)
    }
}
