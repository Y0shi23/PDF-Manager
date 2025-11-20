package com.tango.myapplication.fragment

import com.tango.myapplication.*
import com.tango.myapplication.adapter.FileAdapter
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.GridLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.tango.myapplication.databinding.FragmentFileExplorerBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * ファイルエクスプローラーのメインFragment
 */
class FileExplorerFragment : Fragment() {
    
    private var _binding: FragmentFileExplorerBinding? = null
    private val binding get() = _binding!!

    private lateinit var fileManager: FileManager
    private lateinit var fileAdapter: FileAdapter

    private var currentDirectory: File = Environment.getExternalStorageDirectory()
    private var currentSortType: FileManager.Companion.SortType = FileManager.Companion.SortType.NAME_ASC
    private var isGridView: Boolean = false
    private var loadDirectoryJob: Job? = null
    
    // パーミッション要求（複数）
    private val requestPermissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.values.all { it }
        if (allGranted) {
            loadDirectory(currentDirectory)
        } else {
            showPermissionDeniedDialog()
        }
    }
    
    // Android 11以降のストレージ管理権限要求
    private val requestManageStorageLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (Environment.isExternalStorageManager()) {
                loadDirectory(currentDirectory)
            } else {
                showPermissionDeniedDialog()
            }
        }
    }
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFileExplorerBinding.inflate(inflater, container, false)
        return binding.root
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        fileManager = FileManager()
        setupRecyclerView()
        setupButtons()
        
        checkPermissions()
    }
    
    /**
     * RecyclerViewのセットアップ
     */
    private fun setupRecyclerView() {
        fileAdapter = FileAdapter(
            onItemClick = { fileItem ->
                handleFileClick(fileItem)
            },
            onItemLongClick = { fileItem ->
                showFileOptionsDialog(fileItem)
                true
            },
            onPreviewClick = { fileItem ->
                // プレビューボタンがクリックされた時
                showFilePreview(fileItem)
            }
        )
        
        binding.recyclerView.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = fileAdapter
        }
    }
    
    /**
     * ボタンのセットアップ
     */
    private fun setupButtons() {
        // 上へ移動ボタン
        binding.upButton.setOnClickListener {
            navigateUp()
        }
        
        // ソートボタン
        binding.sortButton.setOnClickListener {
            showSortDialog()
        }
        
        // 表示切替ボタン
        binding.viewButton.setOnClickListener {
            toggleViewMode()
        }
        
        // FAB（新規作成）
        binding.fab.setOnClickListener {
            showCreateDialog()
        }
    }
    
    /**
     * パーミッションチェック
     */
    private fun checkPermissions() {
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                // Android 11以降
                if (Environment.isExternalStorageManager()) {
                    loadDirectory(currentDirectory)
                } else {
                    requestManageStoragePermission()
                }
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.M -> {
                // Android 6.0-10: READ と WRITE 両方が必要
                val readGranted = ContextCompat.checkSelfPermission(
                    requireContext(),
                    Manifest.permission.READ_EXTERNAL_STORAGE
                ) == PackageManager.PERMISSION_GRANTED

                val writeGranted = ContextCompat.checkSelfPermission(
                    requireContext(),
                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                ) == PackageManager.PERMISSION_GRANTED

                if (readGranted && writeGranted) {
                    loadDirectory(currentDirectory)
                } else {
                    requestPermissionsLauncher.launch(
                        arrayOf(
                            Manifest.permission.READ_EXTERNAL_STORAGE,
                            Manifest.permission.WRITE_EXTERNAL_STORAGE
                        )
                    )
                }
            }
            else -> {
                loadDirectory(currentDirectory)
            }
        }
    }
    
    /**
     * ストレージ管理権限の要求（Android 11以降）
     */
    private fun requestManageStoragePermission() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("ストレージへのアクセス")
            .setMessage("ファイルを閲覧するには、ストレージへのアクセス権限が必要です。")
            .setPositiveButton("設定") { _, _ ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
                    intent.data = Uri.parse("package:${requireContext().packageName}")
                    requestManageStorageLauncher.launch(intent)
                }
            }
            .setNegativeButton("キャンセル", null)
            .show()
    }
    
    /**
     * パーミッション拒否時のダイアログ
     */
    private fun showPermissionDeniedDialog() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("権限が必要です")
            .setMessage("ファイルエクスプローラーを使用するには、ストレージへのアクセス権限が必要です。")
            .setPositiveButton("OK", null)
            .show()
    }
    
    /**
     * ディレクトリを読み込む（非同期）
     */
    private fun loadDirectory(directory: File) {
        // 前のジョブをキャンセル
        loadDirectoryJob?.cancel()

        currentDirectory = directory

        // パスを即座に更新
        binding.pathText.text = directory.absolutePath

        // ローディング表示
        binding.emptyView.visibility = View.GONE
        binding.recyclerView.visibility = View.GONE

        loadDirectoryJob = lifecycleScope.launch {
            // IOスレッドでファイルリストを取得
            val fileList = withContext(Dispatchers.IO) {
                fileManager.getFileList(directory, currentSortType)
            }

            // Fragment がデタッチされている場合、または別のディレクトリに移動した場合は処理しない
            val currentBinding = _binding ?: return@launch
            if (currentDirectory != directory) return@launch

            fileAdapter.updateFileList(fileList)

            // ステータスを更新
            val (folderCount, fileCount) = fileManager.getFileCount(fileList)
            currentBinding.statusText.text = "${folderCount}フォルダ、${fileCount}ファイル"

            // 空き容量もIOスレッドで取得
            val availableSpace = withContext(Dispatchers.IO) {
                fileManager.getAvailableSpace(directory)
            }

            // 再度bindingをチェック
            if (_binding == null || currentDirectory != directory) return@launch

            currentBinding.storageText.text = "${availableSpace}空き"

            // 空の状態を表示
            if (fileList.isEmpty()) {
                currentBinding.emptyView.visibility = View.VISIBLE
                currentBinding.recyclerView.visibility = View.GONE
            } else {
                currentBinding.emptyView.visibility = View.GONE
                currentBinding.recyclerView.visibility = View.VISIBLE
            }

            // 上へボタンの有効/無効
            currentBinding.upButton.isEnabled = directory.parentFile != null
        }
    }
    
    /**
     * ファイルクリック処理
     */
    private fun handleFileClick(fileItem: FileItem) {
        if (fileItem.isDirectory) {
            // ディレクトリの場合は移動
            loadDirectory(fileItem.file)
        } else {
            // ファイルの場合
            val mainActivity = activity as? MainActivity
            if (mainActivity?.isThreePaneMode() == true) {
                // 3ペインモード：プレビューに表示
                (activity as? FileSelectionListener)?.onFileSelected(fileItem)
            } else {
                // 通常モード（スマートフォン）：外部アプリで開く
                openFile(fileItem.file)
            }
        }
    }
    
    /**
     * プレビュー画面を表示（スマートフォン用）
     */
    private fun showFilePreview(fileItem: FileItem) {
        val previewFragment = FilePreviewFragment.newInstance()
        
        parentFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, previewFragment)
            .addToBackStack(null)
            .commit()
        
        // フラグメントが表示された後にファイル情報を表示
        parentFragmentManager.executePendingTransactions()
        previewFragment.showFileInfo(fileItem)
    }
    
    /**
     * ファイルを開く
     */
    private fun openFile(file: File) {
        try {
            val uri = FileProvider.getUriForFile(
                requireContext(),
                "${requireContext().packageName}.fileprovider",
                file
            )
            
            val mimeType = getMimeType(file) ?: "*/*"
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            
            startActivity(Intent.createChooser(intent, "ファイルを開く"))
        } catch (e: Exception) {
            Toast.makeText(requireContext(), "ファイルを開けません: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
    
    /**
     * MIMEタイプを取得
     */
    private fun getMimeType(file: File): String? {
        val extension = file.extension
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension)
    }
    
    /**
     * 上のディレクトリへ移動
     */
    private fun navigateUp() {
        currentDirectory.parentFile?.let { parent ->
            loadDirectory(parent)
        }
    }
    
    /**
     * ソートダイアログを表示
     */
    private fun showSortDialog() {
        val sortOptions = arrayOf(
            "名前順（昇順）",
            "名前順（降順）",
            "日付順（新しい順）",
            "日付順（古い順）",
            "サイズ順（大きい順）",
            "サイズ順（小さい順）",
            "種類順"
        )
        
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("並び替え")
            .setItems(sortOptions) { _, which ->
                currentSortType = when (which) {
                    0 -> FileManager.Companion.SortType.NAME_ASC
                    1 -> FileManager.Companion.SortType.NAME_DESC
                    2 -> FileManager.Companion.SortType.DATE_DESC
                    3 -> FileManager.Companion.SortType.DATE_ASC
                    4 -> FileManager.Companion.SortType.SIZE_DESC
                    5 -> FileManager.Companion.SortType.SIZE_ASC
                    6 -> FileManager.Companion.SortType.TYPE
                    else -> FileManager.Companion.SortType.NAME_ASC
                }
                loadDirectory(currentDirectory)
            }
            .show()
    }
    
    /**
     * 表示モードを切り替え（リスト⇔グリッド）
     */
    private fun toggleViewMode() {
        isGridView = !isGridView
        
        // タブレットかどうかを判定してグリッドの列数を決定
        val spanCount = getGridSpanCount()
        
        // LayoutManagerを切り替え
        binding.recyclerView.layoutManager = if (isGridView) {
            GridLayoutManager(requireContext(), spanCount)
        } else {
            LinearLayoutManager(requireContext())
        }
        
        // アダプターの表示モードを切り替え
        fileAdapter.setViewType(
            if (isGridView) FileAdapter.VIEW_TYPE_GRID else FileAdapter.VIEW_TYPE_LIST
        )
        
        // ボタンのテキストを更新
        binding.viewButton.text = if (isGridView) "☰ リスト" else "▦ グリッド"
        
        // トーストで通知
        val message = if (isGridView) "グリッド表示" else "リスト表示"
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
    }
    
    /**
     * 画面サイズに応じてグリッドの列数を取得
     */
    private fun getGridSpanCount(): Int {
        val displayMetrics = resources.displayMetrics
        val screenWidthDp = displayMetrics.widthPixels / displayMetrics.density
        
        return when {
            screenWidthDp >= 900 -> 6  // 大型タブレット（横向き）
            screenWidthDp >= 600 -> 4  // タブレット
            else -> 3                   // スマートフォン
        }
    }
    
    /**
     * ファイルオプションダイアログを表示
     */
    private fun showFileOptionsDialog(fileItem: FileItem) {
        val options = arrayOf(
            "開く",
            "共有",
            "名前を変更",
            "削除",
            "詳細"
        )
        
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(fileItem.name)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> if (fileItem.isDirectory) loadDirectory(fileItem.file) else openFile(fileItem.file)
                    1 -> shareFile(fileItem.file)
                    2 -> showRenameDialog(fileItem)
                    3 -> showDeleteDialog(fileItem)
                    4 -> showFileDetailsDialog(fileItem)
                }
            }
            .show()
    }
    
    /**
     * 新規作成ダイアログ
     */
    private fun showCreateDialog() {
        val options = arrayOf("フォルダ", "テキストファイル")
        
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("新規作成")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> showCreateFolderDialog()
                    1 -> showCreateFileDialog()
                }
            }
            .show()
    }
    
    /**
     * フォルダ作成ダイアログ
     */
    private fun showCreateFolderDialog() {
        val input = android.widget.EditText(requireContext())
        input.hint = "フォルダ名"
        
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("新しいフォルダ")
            .setView(input)
            .setPositiveButton("作成") { _, _ ->
                val folderName = input.text.toString()
                if (folderName.isNotEmpty()) {
                    val newFolder = File(currentDirectory, folderName)
                    if (newFolder.mkdir()) {
                        Toast.makeText(requireContext(), "フォルダを作成しました", Toast.LENGTH_SHORT).show()
                        loadDirectory(currentDirectory)
                    } else {
                        Toast.makeText(requireContext(), "フォルダの作成に失敗しました", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("キャンセル", null)
            .show()
    }
    
    /**
     * ファイル作成ダイアログ
     */
    private fun showCreateFileDialog() {
        val input = android.widget.EditText(requireContext())
        input.hint = "ファイル名"
        
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("新しいファイル")
            .setView(input)
            .setPositiveButton("作成") { _, _ ->
                val fileName = input.text.toString()
                if (fileName.isNotEmpty()) {
                    val newFile = File(currentDirectory, fileName)
                    try {
                        if (newFile.createNewFile()) {
                            Toast.makeText(requireContext(), "ファイルを作成しました", Toast.LENGTH_SHORT).show()
                            loadDirectory(currentDirectory)
                        } else {
                            Toast.makeText(requireContext(), "ファイルの作成に失敗しました", Toast.LENGTH_SHORT).show()
                        }
                    } catch (e: Exception) {
                        Toast.makeText(requireContext(), "エラー: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("キャンセル", null)
            .show()
    }
    
    /**
     * 名前変更ダイアログ
     */
    private fun showRenameDialog(fileItem: FileItem) {
        val input = android.widget.EditText(requireContext())
        input.setText(fileItem.name)
        
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("名前を変更")
            .setView(input)
            .setPositiveButton("変更") { _, _ ->
                val newName = input.text.toString()
                if (newName.isNotEmpty() && newName != fileItem.name) {
                    val newFile = File(currentDirectory, newName)
                    if (fileItem.file.renameTo(newFile)) {
                        Toast.makeText(requireContext(), "名前を変更しました", Toast.LENGTH_SHORT).show()
                        loadDirectory(currentDirectory)
                    } else {
                        Toast.makeText(requireContext(), "名前の変更に失敗しました", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("キャンセル", null)
            .show()
    }
    
    /**
     * 削除確認ダイアログ
     */
    private fun showDeleteDialog(fileItem: FileItem) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("削除の確認")
            .setMessage("「${fileItem.name}」を削除しますか？")
            .setPositiveButton("削除") { _, _ ->
                if (deleteRecursive(fileItem.file)) {
                    Toast.makeText(requireContext(), "削除しました", Toast.LENGTH_SHORT).show()
                    loadDirectory(currentDirectory)
                } else {
                    Toast.makeText(requireContext(), "削除に失敗しました", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("キャンセル", null)
            .show()
    }
    
    /**
     * ファイル詳細ダイアログ
     */
    private fun showFileDetailsDialog(fileItem: FileItem) {
        val details = """
            名前: ${fileItem.name}
            パス: ${fileItem.path}
            種類: ${if (fileItem.isDirectory) "フォルダ" else "ファイル"}
            サイズ: ${fileItem.getFormattedSize()}
            最終更新: ${fileItem.getFormattedDate()}
        """.trimIndent()
        
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("詳細情報")
            .setMessage(details)
            .setPositiveButton("OK", null)
            .show()
    }
    
    /**
     * ファイルを共有
     */
    private fun shareFile(file: File) {
        try {
            val uri = FileProvider.getUriForFile(
                requireContext(),
                "${requireContext().packageName}.fileprovider",
                file
            )
            
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = getMimeType(file) ?: "*/*"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            
            startActivity(Intent.createChooser(intent, "ファイルを共有"))
        } catch (e: Exception) {
            Toast.makeText(requireContext(), "共有に失敗しました: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
    
    /**
     * ファイル/フォルダを再帰的に削除
     */
    private fun deleteRecursive(file: File): Boolean {
        if (file.isDirectory) {
            file.listFiles()?.forEach { child ->
                if (!deleteRecursive(child)) {
                    return false
                }
            }
        }
        return file.delete()
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

