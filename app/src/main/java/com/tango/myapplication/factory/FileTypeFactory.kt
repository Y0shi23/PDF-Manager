package com.tango.myapplication.factory

import android.webkit.MimeTypeMap
import java.io.File

/**
 * ファイルタイプ判定とMIMEタイプを提供するFactory
 */
object FileTypeFactory {
    
    /**
     * ファイルのMIMEタイプを取得
     */
    fun getMimeType(file: File): String {
        return getMimeType(file.name)
    }
    
    /**
     * ファイル名からMIMEタイプを取得
     */
    fun getMimeType(fileName: String): String {
        val extension = fileName.substringAfterLast('.', "").lowercase()
        
        // カスタムMIMEタイプマッピング（よく使われるもの）
        val customMimeTypes = mapOf(
            "pdf" to "application/pdf",
            "txt" to "text/plain",
            "html" to "text/html",
            "xml" to "text/xml",
            "json" to "application/json",
            "zip" to "application/zip",
            "jpg" to "image/jpeg",
            "jpeg" to "image/jpeg",
            "png" to "image/png",
            "gif" to "image/gif",
            "mp4" to "video/mp4",
            "mp3" to "audio/mpeg",
            "apk" to "application/vnd.android.package-archive"
        )
        
        // カスタムマッピングを優先、なければシステムから取得
        return customMimeTypes[extension] 
            ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension) 
            ?: "application/octet-stream"
    }
    
    /**
     * ファイルがプレビュー可能かどうかを判定
     */
    fun isPreviewable(file: File): Boolean {
        return isPreviewable(file.name)
    }
    
    /**
     * ファイル名からプレビュー可能かどうかを判定
     */
    fun isPreviewable(fileName: String): Boolean {
        val category = FileIconFactory.getFileCategory(fileName)
        return when (category) {
            FileIconFactory.FileCategory.PDF,
            FileIconFactory.FileCategory.IMAGE,
            FileIconFactory.FileCategory.TEXT -> true
            else -> false
        }
    }
    
    /**
     * ファイルがテキストファイルかどうかを判定
     */
    fun isTextFile(fileName: String): Boolean {
        val extension = fileName.substringAfterLast('.', "").lowercase()
        return extension in setOf(
            "txt", "md", "log", "json", "xml", "html", "css", 
            "js", "java", "kt", "py", "cpp", "c", "h"
        )
    }
    
    /**
     * ファイルが画像ファイルかどうかを判定
     */
    fun isImageFile(fileName: String): Boolean {
        val category = FileIconFactory.getFileCategory(fileName)
        return category == FileIconFactory.FileCategory.IMAGE
    }
    
    /**
     * ファイルがPDFファイルかどうかを判定
     */
    fun isPdfFile(fileName: String): Boolean {
        return fileName.endsWith(".pdf", ignoreCase = true)
    }
    
    /**
     * ファイルが動画ファイルかどうかを判定
     */
    fun isVideoFile(fileName: String): Boolean {
        val category = FileIconFactory.getFileCategory(fileName)
        return category == FileIconFactory.FileCategory.VIDEO
    }
    
    /**
     * ファイルが音声ファイルかどうかを判定
     */
    fun isAudioFile(fileName: String): Boolean {
        val category = FileIconFactory.getFileCategory(fileName)
        return category == FileIconFactory.FileCategory.AUDIO
    }
    
    /**
     * ファイルがアーカイブファイルかどうかを判定
     */
    fun isArchiveFile(fileName: String): Boolean {
        val category = FileIconFactory.getFileCategory(fileName)
        return category == FileIconFactory.FileCategory.ARCHIVE
    }
}

