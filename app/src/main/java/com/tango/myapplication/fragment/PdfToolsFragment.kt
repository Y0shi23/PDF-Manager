package com.tango.myapplication.fragment

import com.tango.myapplication.*
import com.tango.myapplication.factory.PdfToolFragmentFactory
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.google.android.material.tabs.TabLayoutMediator
import com.tango.myapplication.databinding.FragmentPdfToolsBinding

/**
 * PDF編集ツールのメインFragment
 */
class PdfToolsFragment : Fragment() {
    
    private var _binding: FragmentPdfToolsBinding? = null
    private val binding get() = _binding!!
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPdfToolsBinding.inflate(inflater, container, false)
        return binding.root
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        setupViewPager()
    }
    
    private fun setupViewPager() {
        val adapter = PdfToolsPagerAdapter(requireActivity())
        binding.viewPager.adapter = adapter
        
        // TabLayoutとViewPagerを連携
        TabLayoutMediator(binding.tabLayout, binding.viewPager) { tab, position ->
            tab.text = PdfToolFragmentFactory.getTitle(position)
        }.attach()
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
    
    /**
     * ViewPager2用のAdapter
     * PdfToolFragmentFactoryを使用してFragmentを生成
     */
    private class PdfToolsPagerAdapter(fragmentActivity: FragmentActivity) 
        : FragmentStateAdapter(fragmentActivity) {
        
        override fun getItemCount(): Int = PdfToolFragmentFactory.getToolCount()
        
        override fun createFragment(position: Int): Fragment {
            return PdfToolFragmentFactory.createFragment(position)
        }
    }
}

