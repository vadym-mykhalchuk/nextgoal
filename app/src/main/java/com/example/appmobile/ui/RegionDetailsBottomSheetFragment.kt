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
        val regionId = arguments?.getString(ARG_REGION_ID) ?: return
        val region = UkraineRegion.fromId(regionId) ?: return

        binding.regionTitle.setText(region.nameRes)
        binding.regionPlaceholder.setText(R.string.region_details_placeholder)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val TAG = "RegionDetailsBottomSheet"
        private const val ARG_REGION_ID = "region_id"

        fun newInstance(region: UkraineRegion): RegionDetailsBottomSheetFragment {
            return RegionDetailsBottomSheetFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_REGION_ID, region.id)
                }
            }
        }
    }
}
