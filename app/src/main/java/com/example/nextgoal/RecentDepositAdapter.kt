package com.example.nextgoal

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.nextgoal.databinding.ItemRecentDepositBinding
import androidx.core.content.ContextCompat
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols

data class DisplayRecentDeposit(
    val deposit: RecentDeposit,
    val goalId: String? = null
)

class RecentDepositAdapter(
    private val items: List<DisplayRecentDeposit>,
    private val onItemClick: ((DisplayRecentDeposit) -> Unit)? = null
) : RecyclerView.Adapter<RecentDepositAdapter.RecentDepositViewHolder>() {

    private val numberFormatter = DecimalFormat("#,###").apply {
        decimalFormatSymbols = DecimalFormatSymbols().apply {
            groupingSeparator = ' '
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecentDepositViewHolder {
        val binding = ItemRecentDepositBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return RecentDepositViewHolder(binding)
    }

    override fun onBindViewHolder(holder: RecentDepositViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class RecentDepositViewHolder(
        private val binding: ItemRecentDepositBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: DisplayRecentDeposit) {
            val deposit = item.deposit
            binding.depositTitle.text = formatTitle(binding.root.context, deposit)
            binding.depositDate.text = deposit.date
            val currency = GoalCurrency.fromCode(deposit.currencyCode)
            val (formattedAmount, amountColor) = if (deposit.type == RecentDepositType.MISSED) {
                val neutralAmount = binding.root.context.getString(
                    R.string.insights_amount_with_currency,
                    formatNumber(deposit.amount),
                    currency.shortLabel
                )
                val neutralColor = ContextCompat.getColor(binding.root.context, R.color.text_secondary)
                neutralAmount to neutralColor
            } else {
                val positiveAmount = binding.root.context.getString(
                    R.string.insights_amount_positive_with_currency,
                    formatNumber(deposit.amount),
                    currency.shortLabel
                )
                val positiveColor = ContextCompat.getColor(binding.root.context, R.color.accent_green)
                positiveAmount to positiveColor
            }

            binding.depositAmount.text = formattedAmount
            binding.depositAmount.setTextColor(amountColor)

            binding.root.setOnClickListener {
                onItemClick?.invoke(item)
            }
        }
    }

    private fun formatNumber(value: Int): String = numberFormatter.format(value)

    private fun formatTitle(context: Context, deposit: RecentDeposit): String {
        val typeLabel = when (deposit.type) {
            RecentDepositType.DAILY -> context.getString(R.string.recent_deposit_type_daily)
            RecentDepositType.EXTRA -> context.getString(R.string.recent_deposit_type_extra)
            RecentDepositType.MISSED -> context.getString(R.string.recent_deposit_type_missed)
        }

        val baseTitle = deposit.title.trim()
        return if (baseTitle.isEmpty()) {
            typeLabel
        } else {
            context.getString(R.string.recent_deposit_title_with_type, typeLabel, baseTitle)
        }
    }
}
