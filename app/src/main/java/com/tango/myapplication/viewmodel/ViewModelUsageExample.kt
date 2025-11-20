package com.tango.myapplication.viewmodel

/**
 * ViewModelの使用例
 * 
 * このファイルは実際には使用されませんが、ViewModelの使い方を示すサンプルコードです。
 */

// ==========================================
// 例1: FileExplorerFragmentでViewModelを使う
// ==========================================

/*
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import android.os.Bundle
import android.view.View
import android.os.Environment

class FileExplorerFragment : Fragment() {
    
    // ViewModelを取得（画面回転しても同じインスタンスが保持される）
    private val viewModel: FileExplorerViewModel by viewModels()
    
    // 初期ディレクトリを指定する場合はFactoryを使う
    private val viewModelWithFactory: FileExplorerViewModel by viewModels {
        FileExplorerViewModelFactory(Environment.getExternalStorageDirectory())
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        // LiveDataを監視してUIを更新
        setupObservers()
        
        // 初期ディレクトリを読み込む
        if (savedInstanceState == null) {
            viewModel.loadDirectory(Environment.getExternalStorageDirectory())
        }
    }
    
    private fun setupObservers() {
        // ファイルリストの変更を監視
        viewModel.fileList.observe(viewLifecycleOwner) { fileList ->
            // RecyclerViewのAdapterを更新
            fileAdapter.updateFileList(fileList)
        }
        
        // 現在のディレクトリの変更を監視
        viewModel.currentDirectory.observe(viewLifecycleOwner) { directory ->
            // パスを表示
            binding.pathText.text = directory.absolutePath
        }
        
        // ローディング状態を監視
        viewModel.isLoading.observe(viewLifecycleOwner) { isLoading ->
            binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        }
        
        // エラーメッセージを監視
        viewModel.errorMessage.observe(viewLifecycleOwner) { error ->
            error?.let {
                Toast.makeText(requireContext(), it, Toast.LENGTH_SHORT).show()
                viewModel.clearError()
            }
        }
        
        // 表示モードの変更を監視
        viewModel.isGridView.observe(viewLifecycleOwner) { isGridView ->
            val viewType = if (isGridView) {
                FileAdapter.VIEW_TYPE_GRID
            } else {
                FileAdapter.VIEW_TYPE_LIST
            }
            fileAdapter.setViewType(viewType)
        }
        
        // 選択されたファイルを監視
        viewModel.selectedFiles.observe(viewLifecycleOwner) { selectedFiles ->
            // 選択数を表示
            binding.selectedCountText.text = "${selectedFiles.size}個選択中"
        }
    }
    
    // ボタンクリック時の処理
    private fun setupButtons() {
        // 表示モード切り替え
        binding.viewModeButton.setOnClickListener {
            viewModel.toggleViewMode()
        }
        
        // ソート変更
        binding.sortButton.setOnClickListener {
            showSortDialog()
        }
        
        // 戻るボタン
        binding.backButton.setOnClickListener {
            viewModel.navigateUp()
        }
    }
    
    // ディレクトリをクリックした時
    private fun onDirectoryClick(fileItem: FileItem) {
        if (fileItem.isDirectory) {
            viewModel.loadDirectory(fileItem.file)
        }
    }
    
    // ファイルを長押しした時
    private fun onFileLongClick(fileItem: FileItem) {
        viewModel.toggleFileSelection(fileItem)
    }
    
    // ソートダイアログを表示
    private fun showSortDialog() {
        // ソート方法を選択
        val sortType = FileManager.Companion.SortType.NAME_ASC
        viewModel.changeSortType(sortType)
    }
}
*/

// ==========================================
// 例2: FilePreviewFragmentでViewModelを使う
// ==========================================

/*
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels

class FilePreviewFragment : Fragment() {
    
    // ViewModelを取得
    private val viewModel: FilePreviewViewModel by viewModels()
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        setupObservers()
        setupButtons()
    }
    
    private fun setupObservers() {
        // ファイル情報の変更を監視
        viewModel.currentFileItem.observe(viewLifecycleOwner) { fileItem ->
            fileItem?.let {
                binding.fileName.text = it.name
                binding.fileInfo.text = it.getFormattedSize()
            }
        }
        
        // プレビュービットマップの変更を監視
        viewModel.previewBitmap.observe(viewLifecycleOwner) { bitmap ->
            binding.pdfPageImage.setImageBitmap(bitmap)
        }
        
        // ページ番号の変更を監視
        viewModel.currentPageNum.observe(viewLifecycleOwner) { pageNum ->
            updatePageInfo()
        }
        
        // 総ページ数の変更を監視
        viewModel.totalPages.observe(viewLifecycleOwner) { totalPages ->
            updatePageInfo()
        }
        
        // ローディング状態を監視
        viewModel.isLoading.observe(viewLifecycleOwner) { isLoading ->
            binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        }
        
        // プレビュー可能かどうかを監視
        viewModel.isPreviewAvailable.observe(viewLifecycleOwner) { isAvailable ->
            binding.previewContainer.visibility = if (isAvailable) View.VISIBLE else View.GONE
        }
    }
    
    private fun setupButtons() {
        // 前のページボタン
        binding.prevPageButton.setOnClickListener {
            viewModel.previousPage()
        }
        
        // 次のページボタン
        binding.nextPageButton.setOnClickListener {
            viewModel.nextPage()
        }
        
        // ボタンの有効/無効を更新
        updateNavigationButtons()
    }
    
    private fun updatePageInfo() {
        val current = viewModel.currentPageNum.value ?: 0
        val total = viewModel.totalPages.value ?: 0
        binding.pageNumberText.text = "${current + 1} / $total"
        
        updateNavigationButtons()
    }
    
    private fun updateNavigationButtons() {
        binding.prevPageButton.isEnabled = viewModel.hasPreviousPage()
        binding.nextPageButton.isEnabled = viewModel.hasNextPage()
    }
    
    // ファイルを表示
    fun showFileInfo(fileItem: FileItem) {
        viewModel.loadFile(fileItem)
    }
}
*/

// ==========================================
// 例3: ActivityでViewModelを共有する
// ==========================================

/*
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.viewModels

class MainActivity : AppCompatActivity() {
    
    // ActivityスコープのViewModel
    private val sharedViewModel: FileExplorerViewModel by viewModels()
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // このViewModelは、同じActivityに属するすべてのFragmentで共有できる
    }
}

// Fragment側でActivity共有のViewModelを取得
class SomeFragment : Fragment() {
    // activityViewModels()を使うとActivityのViewModelにアクセスできる
    private val sharedViewModel: FileExplorerViewModel by activityViewModels()
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        // ActivityとFragmentで同じデータを共有できる
        sharedViewModel.fileList.observe(viewLifecycleOwner) { fileList ->
            // ...
        }
    }
}
*/

// ==========================================
// 例4: ViewModelのテスト
// ==========================================

/*
import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*

class FileExplorerViewModelTest {
    
    // LiveDataを同期的にテストするためのルール
    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()
    
    @Test
    fun testLoadDirectory() {
        // ViewModelを作成
        val viewModel = FileExplorerViewModel()
        
        // テスト用のディレクトリ
        val testDir = File("/sdcard/Download")
        
        // ディレクトリを読み込む
        viewModel.loadDirectory(testDir)
        
        // LiveDataの値を検証
        assertEquals(testDir, viewModel.currentDirectory.value)
        assertNotNull(viewModel.fileList.value)
    }
    
    @Test
    fun testToggleViewMode() {
        val viewModel = FileExplorerViewModel()
        
        // 初期値はfalse（リストビュー）
        assertEquals(false, viewModel.isGridView.value)
        
        // 切り替え
        viewModel.toggleViewMode()
        
        // グリッドビューになる
        assertEquals(true, viewModel.isGridView.value)
    }
}
*/




