package com.tango.myapplication.factory

import androidx.fragment.app.Fragment
import com.tango.myapplication.fragment.PdfMergeFragment
import com.tango.myapplication.fragment.PdfReorderFragment
import com.tango.myapplication.fragment.PdfSplitFragment

/**
 * PDFツール用のFragmentを生成するFactory
 */
object PdfToolFragmentFactory {
    
    /**
     * PDFツールのタイプ
     */
    enum class PdfToolType {
        SPLIT,      // 分割
        MERGE,      // 結合
        REORDER     // 並び替え
    }
    
    /**
     * タイプに応じたFragmentを生成
     */
    fun createFragment(type: PdfToolType): Fragment {
        return when (type) {
            PdfToolType.SPLIT -> PdfSplitFragment()
            PdfToolType.MERGE -> PdfMergeFragment()
            PdfToolType.REORDER -> PdfReorderFragment()
        }
    }
    
    /**
     * インデックスに応じたFragmentを生成（ViewPager用）
     */
    fun createFragment(position: Int): Fragment {
        return when (position) {
            0 -> createFragment(PdfToolType.SPLIT)
            1 -> createFragment(PdfToolType.MERGE)
            2 -> createFragment(PdfToolType.REORDER)
            else -> createFragment(PdfToolType.SPLIT)
        }
    }
    
    /**
     * インデックスからタイプを取得
     */
    fun getTypeByPosition(position: Int): PdfToolType {
        return when (position) {
            0 -> PdfToolType.SPLIT
            1 -> PdfToolType.MERGE
            2 -> PdfToolType.REORDER
            else -> PdfToolType.SPLIT
        }
    }
    
    /**
     * タイプに応じたタイトルを取得
     */
    fun getTitle(type: PdfToolType): String {
        return when (type) {
            PdfToolType.SPLIT -> "分割"
            PdfToolType.MERGE -> "結合"
            PdfToolType.REORDER -> "並び替え"
        }
    }
    
    /**
     * インデックスに応じたタイトルを取得
     */
    fun getTitle(position: Int): String {
        return getTitle(getTypeByPosition(position))
    }
    
    /**
     * 利用可能なツールの数を取得
     */
    fun getToolCount(): Int = PdfToolType.values().size
}




