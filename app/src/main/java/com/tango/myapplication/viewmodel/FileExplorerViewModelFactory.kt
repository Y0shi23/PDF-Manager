package com.tango.myapplication.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import java.io.File

/**
 * FileExplorerViewModel用のFactory
 * 初期ディレクトリを指定してViewModelを生成する例
 */
class FileExplorerViewModelFactory(
    private val initialDirectory: File? = null
) : ViewModelProvider.Factory {
    
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(FileExplorerViewModel::class.java)) {
            val viewModel = FileExplorerViewModel()
            
            // 初期ディレクトリが指定されていれば読み込む
            initialDirectory?.let {
                viewModel.loadDirectory(it)
            }
            
            return viewModel as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}

/**
 * FilePreviewViewModel用のFactory（拡張可能）
 */
class FilePreviewViewModelFactory : ViewModelProvider.Factory {
    
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(FilePreviewViewModel::class.java)) {
            return FilePreviewViewModel() as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}




