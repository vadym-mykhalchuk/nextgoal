package com.example.appmobile

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.appmobile.databinding.ItemRecentDepositBinding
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
            binding.depositTitle.text = item.title
            binding.depositDate.text = item.date
            val currency = GoalCurrency.fromCode(item.currencyCode)
            val formattedAmount = binding.root.context.getString(
                R.string.insights_amount_positive_with_currency,
                formatNumber(item.amount),
                currency.shortLabel
            )
            binding.depositAmount.text = formattedAmount
        }
    }

    private fun formatNumber(value: Int): String = numberFormatter.format(value)
}
