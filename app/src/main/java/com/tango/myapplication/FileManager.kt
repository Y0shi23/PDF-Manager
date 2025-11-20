package com.tango.myapplication

import java.io.File

/**
 * ファイル操作を管理するクラス
 */
class FileManager {
    
    companion object {
        // ソート方法の定義
        enum class SortType {
            NAME_ASC,      // 名前順（昇順）
            NAME_DESC,     // 名前順（降順）
            DATE_ASC,      // 日付順（古い順）
            DATE_DESC,     // 日付順（新しい順）
            SIZE_ASC,      // サイズ順（小さい順）
            SIZE_DESC,     // サイズ順（大きい順）
            TYPE           // 種類順
        }
    }
    
    /**
     * 指定されたディレクトリ内のファイルとフォルダを取得
     */
    fun getFileList(directory: File, sortType: SortType = SortType.NAME_ASC): List<FileItem> {
        if (!directory.exists() || !directory.isDirectory) {
            return emptyList()
        }
        
        val files = directory.listFiles() ?: return emptyList()
        val fileItems = files.map { FileItem(it) }
        
        return sortFileList(fileItems, sortType)
    }
    
    /**
     * ファイルリストをソート
     */
    private fun sortFileList(fileItems: List<FileItem>, sortType: SortType): List<FileItem> {
        val sorted = when (sortType) {
            SortType.NAME_ASC -> fileItems.sortedWith(
                compareBy<FileItem> { !it.isDirectory }.thenBy { it.name.lowercase() }
            )
            SortType.NAME_DESC -> fileItems.sortedWith(
                compareBy<FileItem> { !it.isDirectory }.thenByDescending { it.name.lowercase() }
            )
            SortType.DATE_ASC -> fileItems.sortedWith(
                compareBy<FileItem> { !it.isDirectory }.thenBy { it.lastModified }
            )
            SortType.DATE_DESC -> fileItems.sortedWith(
                compareBy<FileItem> { !it.isDirectory }.thenByDescending { it.lastModified }
            )
            SortType.SIZE_ASC -> fileItems.sortedWith(
                compareBy<FileItem> { !it.isDirectory }.thenBy { it.size }
            )
            SortType.SIZE_DESC -> fileItems.sortedWith(
                compareBy<FileItem> { !it.isDirectory }.thenByDescending { it.size }
            )
            SortType.TYPE -> fileItems.sortedWith(
                compareBy<FileItem> { !it.isDirectory }
                    .thenBy { it.file.extension.lowercase() }
                    .thenBy { it.name.lowercase() }
            )
        }
        
        return sorted
    }
    
    /**
     * ストレージの空き容量を取得
     */
    fun getAvailableSpace(directory: File): String {
        val availableBytes = directory.freeSpace
        return when {
            availableBytes < 1024 * 1024 -> String.format("%.1f KB", availableBytes / 1024.0)
            availableBytes < 1024 * 1024 * 1024 -> String.format("%.1f MB", availableBytes / (1024.0 * 1024.0))
            else -> String.format("%.1f GB", availableBytes / (1024.0 * 1024.0 * 1024.0))
        }
    }
    
    /**
     * ファイル数とフォルダ数をカウント
     */
    fun getFileCount(fileItems: List<FileItem>): Pair<Int, Int> {
        var folderCount = 0
        var fileCount = 0
        
        fileItems.forEach {
            if (it.isDirectory) folderCount++ else fileCount++
        }
        
        return Pair(folderCount, fileCount)
    }
}

