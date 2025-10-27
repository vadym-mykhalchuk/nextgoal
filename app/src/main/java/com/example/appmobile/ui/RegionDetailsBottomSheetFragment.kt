package com.example.appmobile.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.appmobile.R
import com.example.appmobile.databinding.FragmentRegionDetailsBottomSheetBinding
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

class RegionDetailsBottomSheetFragment : BottomSheetDialogFragment() {

    private var _binding: FragmentRegionDetailsBottomSheetBinding? = null
    private val binding get() = _binding!!
    private val discoveryAdapter = RegionDiscoveryAdapter()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRegionDetailsBottomSheetBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.discoveriesList.layoutManager = LinearLayoutManager(requireContext())
        binding.discoveriesList.adapter = discoveryAdapter
        val regionId = arguments?.getString(ARG_REGION_ID)
        val fallbackName = arguments?.getString(ARG_REGION_NAME)
        val region = UkraineRegion.fromIdentifier(regionId, fallbackName)

        if (region != null) {
            binding.regionTitle.setText(region.nameRes)
        } else if (!fallbackName.isNullOrBlank()) {
            binding.regionTitle.text = fallbackName
        } else {
            binding.regionTitle.setText(R.string.region_details_unknown_region)
        }

        val discoveries = region?.let { RegionDiscoveryCatalog.getDiscoveries(it) }.orEmpty()

        if (discoveries.isNotEmpty()) {
            discoveryAdapter.submitList(discoveries)
            binding.discoveriesTitle.isVisible = true
            binding.regionSubtitle.isVisible = true
            binding.regionSubtitle.text = resources.getQuantityString(
                R.plurals.region_details_discoveries_count,
                discoveries.size,
                discoveries.size
            )
            binding.discoveriesList.isVisible = true
            binding.regionPlaceholder.isVisible = false
        } else {
            discoveryAdapter.submitList(emptyList())
            binding.discoveriesTitle.isVisible = false
            binding.regionSubtitle.isVisible = false
            binding.regionSubtitle.text = ""
            binding.discoveriesList.isVisible = false
            binding.regionPlaceholder.isVisible = true
            binding.regionPlaceholder.text = if (!fallbackName.isNullOrBlank()) {
                getString(R.string.region_details_placeholder_named, fallbackName)
            } else {
                getString(R.string.region_details_placeholder)
            }
        }

        binding.closeButton.setOnClickListener { dismiss() }
        binding.acknowledgeButton.setOnClickListener { dismiss() }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.discoveriesList.adapter = null
        _binding = null
    }

    companion object {
        const val TAG = "RegionDetailsBottomSheet"
        private const val ARG_REGION_ID = "region_id"
        private const val ARG_REGION_NAME = "region_name"

        fun newInstance(region: UkraineRegion): RegionDetailsBottomSheetFragment {
            return RegionDetailsBottomSheetFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_REGION_ID, region.id)
                }
            }
        }

        fun newInstance(region: UkraineMapRegion): RegionDetailsBottomSheetFragment {
            return RegionDetailsBottomSheetFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_REGION_ID, region.id)
                    putString(ARG_REGION_NAME, region.name)
                }
            }
        }
    }
}
