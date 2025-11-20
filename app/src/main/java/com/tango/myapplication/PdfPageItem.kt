package com.tango.myapplication

import android.graphics.Bitmap

/**
 * PDFページ情報を保持するデータクラス
 */
data class PdfPageItem(
    val pageNumber: Int,
    val thumbnail: Bitmap? = null
)

