package com.example.nextgoal

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.nextgoal.databinding.ItemRecentDepositBinding
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols

class RecentDepositAdapter(
    private val items: List<RecentDeposit>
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

        fun bind(item: RecentDeposit) {
            binding.depositTitle.text = formatTitle(binding.root.context, item)
            binding.depositDate.text = item.date
            val currency = GoalCurrency.fromCode(item.currencyCode)
            val formattedAmount = binding.root.context.getString(
                when (item.type) {
                    RecentDepositType.MISSED -> R.string.insights_amount_negative_with_currency
                    else -> R.string.insights_amount_positive_with_currency
                },
                formatNumber(item.amount),
                currency.shortLabel
            )
            binding.depositAmount.text = formattedAmount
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
