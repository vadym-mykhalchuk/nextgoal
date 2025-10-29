package com.example.appmobile.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.example.appmobile.databinding.ItemRegionDiscoveryBinding

class RegionDiscoveryAdapter : RecyclerView.Adapter<RegionDiscoveryAdapter.RegionDiscoveryViewHolder>() {

    private val items = mutableListOf<RegionDiscovery>()

    fun submitList(discoveries: List<RegionDiscovery>) {
        items.clear()
        items.addAll(discoveries)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RegionDiscoveryViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        val binding = ItemRegionDiscoveryBinding.inflate(inflater, parent, false)
        return RegionDiscoveryViewHolder(binding)
    }

    override fun onBindViewHolder(holder: RegionDiscoveryViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    class RegionDiscoveryViewHolder(
        private val binding: ItemRegionDiscoveryBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: RegionDiscovery) {
            binding.oblastTitle.setText(item.oblastNameRes)
            binding.highlightLabel.text = item.highlight
            binding.eraValue.text = item.era
            binding.descriptionText.text = item.description

            val hasEra = item.era.isNotBlank()
            binding.eraContainer.isVisible = hasEra

            if (item.imageRes != null) {
                binding.discoveryImage.isVisible = true
                binding.discoveryImage.setImageResource(item.imageRes)
            } else {
                binding.discoveryImage.isVisible = false
                binding.discoveryImage.setImageDrawable(null)
            }
        }
    }
}
