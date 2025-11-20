package com.tango.myapplication.factory

import java.io.File

/**
 * ファイルの種類に応じたアイコンを提供するFactory
 * ファイル拡張子やタイプに基づいて適切なアイコン（絵文字）を返す
 */
object FileIconFactory {
    
    /**
     * ファイルに対応するアイコンを取得
     */
    fun getIcon(file: File): String {
        return getIcon(file.name, file.isDirectory)
    }
    
    /**
     * ファイル名とディレクトリフラグからアイコンを取得
     */
    fun getIcon(fileName: String, isDirectory: Boolean): String {
        if (isDirectory) return "📁"
        
        val extension = fileName.substringAfterLast('.', "").lowercase()
        return getIconByExtension(extension)
    }
    
    /**
     * ファイル拡張子からアイコンを取得
     */
    fun getIconByExtension(extension: String): String {
        return when (extension) {
            // ドキュメント
            "pdf" -> "📄"
            "txt", "md", "log" -> "📄"
            "doc", "docx" -> "📝"
            "xls", "xlsx", "csv" -> "📊"
            "ppt", "pptx" -> "📊"
            
            // 画像
            "jpg", "jpeg", "png", "gif", "bmp", "webp", "svg" -> "🖼️"
            
            // 動画
            "mp4", "avi", "mkv", "mov", "wmv", "flv", "webm" -> "🎬"
            
            // 音声
            "mp3", "wav", "flac", "aac", "ogg", "m4a", "wma" -> "🎵"
            
            // アーカイブ
            "zip", "rar", "7z", "tar", "gz", "bz2" -> "📦"
            
            // プログラミング
            "java", "kt", "kts", "py", "js", "ts", "cpp", "c", "h" -> "💻"
            "html", "css", "xml", "json", "yaml", "yml" -> "💻"
            
            // Android
            "apk" -> "📱"
            
            // その他
            else -> "📄"
        }
    }
    
    /**
     * ファイルタイプのカテゴリを取得
     */
    fun getFileCategory(fileName: String): FileCategory {
        val extension = fileName.substringAfterLast('.', "").lowercase()
        
        return when (extension) {
            "pdf" -> FileCategory.PDF
            "txt", "md", "log" -> FileCategory.TEXT
            "doc", "docx", "xls", "xlsx", "ppt", "pptx", "csv" -> FileCategory.DOCUMENT
            "jpg", "jpeg", "png", "gif", "bmp", "webp", "svg" -> FileCategory.IMAGE
            "mp4", "avi", "mkv", "mov", "wmv", "flv", "webm" -> FileCategory.VIDEO
            "mp3", "wav", "flac", "aac", "ogg", "m4a", "wma" -> FileCategory.AUDIO
            "zip", "rar", "7z", "tar", "gz", "bz2" -> FileCategory.ARCHIVE
            "java", "kt", "kts", "py", "js", "ts", "cpp", "c", "h", 
            "html", "css", "xml", "json", "yaml", "yml" -> FileCategory.CODE
            "apk" -> FileCategory.APK
            else -> FileCategory.OTHER
        }
    }
    
    /**
     * ファイルカテゴリの列挙型
     */
    enum class FileCategory {
        PDF,
        TEXT,
        DOCUMENT,
        IMAGE,
        VIDEO,
        AUDIO,
        ARCHIVE,
        CODE,
        APK,
        OTHER
    }
}

