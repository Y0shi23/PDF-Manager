package com.tango.myapplication.viewmodel

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tango.myapplication.FileItem
import com.tango.myapplication.factory.FileTypeFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * ファイルプレビューのViewModel
 * PDFページ管理とプレビュー状態を保持
 */
class FilePreviewViewModel : ViewModel() {
    
    // 現在のファイル
    private val _currentFile = MutableLiveData<File?>()
    val currentFile: LiveData<File?> = _currentFile
    
    // 現在のファイル情報
    private val _currentFileItem = MutableLiveData<FileItem?>()
    val currentFileItem: LiveData<FileItem?> = _currentFileItem
    
    // 現在のページ番号
    private val _currentPageNum = MutableLiveData(0)
    val currentPageNum: LiveData<Int> = _currentPageNum
    
    // 総ページ数
    private val _totalPages = MutableLiveData(0)
    val totalPages: LiveData<Int> = _totalPages
    
    // プレビュー用ビットマップ
    private val _previewBitmap = MutableLiveData<Bitmap?>()
    val previewBitmap: LiveData<Bitmap?> = _previewBitmap
    
    // ローディング状態
    private val _isLoading = MutableLiveData(false)
    val isLoading: LiveData<Boolean> = _isLoading
    
    // エラーメッセージ
    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> = _errorMessage
    
    // プレビュー可能かどうか
    private val _isPreviewAvailable = MutableLiveData(false)
    val isPreviewAvailable: LiveData<Boolean> = _isPreviewAvailable
    
    /**
     * ファイルを設定してプレビューを読み込む
     */
    fun loadFile(fileItem: FileItem) {
        _currentFile.value = fileItem.file
        _currentFileItem.value = fileItem
        _currentPageNum.value = 0
        _errorMessage.value = null
        
        // プレビュー可能かチェック
        val previewable = FileTypeFactory.isPreviewable(fileItem.name)
        _isPreviewAvailable.value = previewable
        
        if (previewable && FileTypeFactory.isPdfFile(fileItem.name)) {
            loadPdfFile(fileItem.file)
        }
    }
    
    /**
     * PDFファイルを読み込む
     */
    private fun loadPdfFile(file: File) {
        viewModelScope.launch {
            _isLoading.value = true
            
            try {
                val pageCount = withContext(Dispatchers.IO) {
                    getPdfPageCount(file)
                }
                
                _totalPages.value = pageCount
                
                if (pageCount > 0) {
                    loadPage(0)
                }
            } catch (e: Exception) {
                _errorMessage.value = "PDFの読み込みに失敗しました: ${e.message}"
                _isPreviewAvailable.value = false
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    /**
     * 指定ページを読み込む
     */
    fun loadPage(pageNum: Int) {
        val file = _currentFile.value ?: return
        val total = _totalPages.value ?: 0
        
        if (pageNum < 0 || pageNum >= total) return
        
        viewModelScope.launch {
            _isLoading.value = true
            
            try {
                val bitmap = withContext(Dispatchers.IO) {
                    renderPdfPage(file, pageNum)
                }
                
                _currentPageNum.value = pageNum
                _previewBitmap.value = bitmap
            } catch (e: Exception) {
                _errorMessage.value = "ページの読み込みに失敗しました: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    /**
     * 次のページへ
     */
    fun nextPage() {
        val current = _currentPageNum.value ?: 0
        val total = _totalPages.value ?: 0
        
        if (current < total - 1) {
            loadPage(current + 1)
        }
    }
    
    /**
     * 前のページへ
     */
    fun previousPage() {
        val current = _currentPageNum.value ?: 0
        
        if (current > 0) {
            loadPage(current - 1)
        }
    }
    
    /**
     * 次のページがあるか
     */
    fun hasNextPage(): Boolean {
        val current = _currentPageNum.value ?: 0
        val total = _totalPages.value ?: 0
        return current < total - 1
    }
    
    /**
     * 前のページがあるか
     */
    fun hasPreviousPage(): Boolean {
        val current = _currentPageNum.value ?: 0
        return current > 0
    }
    
    /**
     * PDFのページ数を取得（内部処理）
     */
    private fun getPdfPageCount(file: File): Int {
        return try {
            val fileDescriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            val pdfRenderer = PdfRenderer(fileDescriptor)
            val count = pdfRenderer.pageCount
            pdfRenderer.close()
            fileDescriptor.close()
            count
        } catch (e: Exception) {
            0
        }
    }
    
    /**
     * PDFページをビットマップにレンダリング（内部処理）
     */
    private fun renderPdfPage(file: File, pageNum: Int): Bitmap? {
        return try {
            val fileDescriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            val pdfRenderer = PdfRenderer(fileDescriptor)
            
            if (pdfRenderer.pageCount > pageNum) {
                val page = pdfRenderer.openPage(pageNum)
                
                // ビットマップを作成
                val scale = 2.0f
                val bitmap = Bitmap.createBitmap(
                    (page.width * scale).toInt(),
                    (page.height * scale).toInt(),
                    Bitmap.Config.ARGB_8888
                )
                
                // 白い背景で塗りつぶし
                bitmap.eraseColor(android.graphics.Color.WHITE)
                
                // ページをビットマップにレンダリング
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                
                page.close()
                pdfRenderer.close()
                fileDescriptor.close()
                
                bitmap
            } else {
                pdfRenderer.close()
                fileDescriptor.close()
                null
            }
        } catch (e: Exception) {
            null
        }
    }
    
    /**
     * リソースのクリーンアップ
     */
    override fun onCleared() {
        super.onCleared()
        _previewBitmap.value?.recycle()
        _previewBitmap.value = null
    }
    
    /**
     * エラーメッセージをクリア
     */
    fun clearError() {
        _errorMessage.value = null
    }
}

