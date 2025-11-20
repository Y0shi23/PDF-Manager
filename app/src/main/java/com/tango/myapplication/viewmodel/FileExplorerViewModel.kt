package com.tango.myapplication.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tango.myapplication.FileItem
import com.tango.myapplication.FileManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * ファイルエクスプローラーのViewModel
 * UIロジックとビジネスロジックを分離し、画面回転にも対応
 */
class FileExplorerViewModel : ViewModel() {
    
    private val fileManager = FileManager()
    
    // 現在のディレクトリ
    private val _currentDirectory = MutableLiveData<File>()
    val currentDirectory: LiveData<File> = _currentDirectory
    
    // ファイルリスト
    private val _fileList = MutableLiveData<List<FileItem>>()
    val fileList: LiveData<List<FileItem>> = _fileList
    
    // ソートタイプ
    private val _sortType = MutableLiveData(FileManager.Companion.SortType.NAME_ASC)
    val sortType: LiveData<FileManager.Companion.SortType> = _sortType
    
    // 表示モード（リスト/グリッド）
    private val _isGridView = MutableLiveData(false)
    val isGridView: LiveData<Boolean> = _isGridView
    
    // ローディング状態
    private val _isLoading = MutableLiveData(false)
    val isLoading: LiveData<Boolean> = _isLoading
    
    // エラーメッセージ
    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> = _errorMessage
    
    // 選択されたファイルのリスト
    private val _selectedFiles = MutableLiveData<MutableList<FileItem>>(mutableListOf())
    val selectedFiles: LiveData<MutableList<FileItem>> = _selectedFiles
    
    /**
     * ディレクトリを読み込む
     */
    fun loadDirectory(directory: File) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            
            try {
                val files = withContext(Dispatchers.IO) {
                    fileManager.getFileList(directory, _sortType.value ?: FileManager.Companion.SortType.NAME_ASC)
                }
                
                _currentDirectory.value = directory
                _fileList.value = files
            } catch (e: Exception) {
                _errorMessage.value = "ディレクトリの読み込みに失敗しました: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    /**
     * ソート方法を変更
     */
    fun changeSortType(newSortType: FileManager.Companion.SortType) {
        _sortType.value = newSortType
        _currentDirectory.value?.let { loadDirectory(it) }
    }
    
    /**
     * 表示モードを切り替え
     */
    fun toggleViewMode() {
        _isGridView.value = !(_isGridView.value ?: false)
    }
    
    /**
     * ファイルの選択状態を切り替え
     */
    fun toggleFileSelection(fileItem: FileItem) {
        val currentList = _selectedFiles.value ?: mutableListOf()
        
        if (currentList.contains(fileItem)) {
            currentList.remove(fileItem)
        } else {
            currentList.add(fileItem)
        }
        
        _selectedFiles.value = currentList
        
        // ファイルリストも更新（選択状態の反映）
        _fileList.value = _fileList.value?.map {
            if (it.path == fileItem.path) {
                it.copy(isSelected = !it.isSelected)
            } else {
                it
            }
        }
    }
    
    /**
     * すべての選択を解除
     */
    fun clearSelection() {
        _selectedFiles.value?.clear()
        _selectedFiles.value = mutableListOf()
        
        // ファイルリストの選択状態もクリア
        _fileList.value = _fileList.value?.map {
            it.copy(isSelected = false)
        }
    }
    
    /**
     * 親ディレクトリに移動
     */
    fun navigateUp(): Boolean {
        val current = _currentDirectory.value ?: return false
        val parent = current.parentFile ?: return false
        
        loadDirectory(parent)
        return true
    }
    
    /**
     * ファイル/ディレクトリを削除
     */
    fun deleteFile(fileItem: FileItem) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    fileItem.file.deleteRecursively()
                }
                
                // リストを再読み込み
                _currentDirectory.value?.let { loadDirectory(it) }
            } catch (e: Exception) {
                _errorMessage.value = "削除に失敗しました: ${e.message}"
            }
        }
    }
    
    /**
     * エラーメッセージをクリア
     */
    fun clearError() {
        _errorMessage.value = null
    }
}

