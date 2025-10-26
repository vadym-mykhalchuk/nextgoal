package com.example.appmobile.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.example.appmobile.R
import com.example.appmobile.databinding.FragmentRegionDetailsBottomSheetBinding
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

class RegionDetailsBottomSheetFragment : BottomSheetDialogFragment() {

    private var _binding: FragmentRegionDetailsBottomSheetBinding? = null
    private val binding get() = _binding!!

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
        val regionId = arguments?.getString(ARG_REGION_ID)
        val region = regionId?.let { UkraineRegion.fromId(it) }
        val fallbackName = arguments?.getString(ARG_REGION_NAME)

        if (region != null) {
            binding.regionTitle.setText(region.nameRes)
        } else if (!fallbackName.isNullOrBlank()) {
            binding.regionTitle.text = fallbackName
        } else {
            binding.regionTitle.setText(R.string.region_details_unknown_region)
        }

        binding.regionPlaceholder.setText(R.string.region_details_placeholder)

        binding.closeButton.setOnClickListener { dismiss() }
        binding.acknowledgeButton.setOnClickListener { dismiss() }
    }

    override fun onDestroyView() {
        super.onDestroyView()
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
