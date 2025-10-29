package com.example.appmobile

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.appmobile.databinding.ItemRecentDepositBinding
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols

class RecentDepositAdapter(
    private val items: List<RecentDeposit>,
    private val onItemClick: ((RecentDeposit, Int) -> Unit)? = null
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

            val context = binding.root.context
            val typeLabel = when (item.type) {
                RecentDepositType.DAILY -> context.getString(R.string.recent_deposit_type_daily)
                RecentDepositType.EXTRA -> context.getString(R.string.recent_deposit_type_extra)
            }
            binding.depositDate.text = if (item.date.isNotBlank()) {
                context.getString(R.string.recent_deposit_date_with_type, item.date, typeLabel)
            } else {
                typeLabel
            }

            val currency = GoalCurrency.fromCode(item.currencyCode)
            val formattedAmount = context.getString(
                R.string.insights_amount_positive_with_currency,
                formatNumber(item.amount),
                currency.shortLabel
            )
            binding.depositAmount.text = formattedAmount

            binding.root.setOnClickListener {
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    onItemClick?.invoke(item, position)
                }
            }
            val isClickable = onItemClick != null
            binding.root.isClickable = isClickable
            binding.root.isFocusable = isClickable
        }
    }

    private fun formatNumber(value: Int): String = numberFormatter.format(value)
}
