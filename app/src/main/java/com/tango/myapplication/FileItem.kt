package com.tango.myapplication

import com.tango.myapplication.factory.FileIconFactory
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

/**
 * ファイルやフォルダの情報を保持するデータクラス
 */
data class FileItem(
    val file: File,
    val name: String = file.name,
    val path: String = file.absolutePath,
    val isDirectory: Boolean = file.isDirectory,
    val size: Long = if (file.isDirectory) 0 else file.length(),
    val lastModified: Long = file.lastModified(),
    var isSelected: Boolean = false
) {
    /**
     * ファイルサイズを読みやすい形式に変換
     */
    fun getFormattedSize(): String {
        if (isDirectory) {
            val itemCount = file.listFiles()?.size ?: 0
            return "${itemCount}個のアイテム"
        }
        
        return when {
            size < 1024 -> "$size B"
            size < 1024 * 1024 -> String.format("%.1f KB", size / 1024.0)
            size < 1024 * 1024 * 1024 -> String.format("%.1f MB", size / (1024.0 * 1024.0))
            else -> String.format("%.1f GB", size / (1024.0 * 1024.0 * 1024.0))
        }
    }
    
    /**
     * 最終更新日時を読みやすい形式に変換
     */
    fun getFormattedDate(): String {
        val sdf = SimpleDateFormat("yyyy/MM/dd", Locale.getDefault())
        return sdf.format(Date(lastModified))
    }
    
    /**
     * ファイルの種類に応じたアイコンのリソースIDを取得
     * FileIconFactoryに委譲
     */
    fun getIconResource(): String {
        return FileIconFactory.getIcon(name, isDirectory)
    }
}

