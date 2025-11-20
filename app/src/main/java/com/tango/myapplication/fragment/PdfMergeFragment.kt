package com.tango.myapplication.fragment

import com.tango.myapplication.*
import com.tango.myapplication.adapter.PdfFileAdapter
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.documentfile.provider.DocumentFile
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.tango.myapplication.databinding.FragmentPdfMergeBinding
import kotlinx.coroutines.launch
import java.io.File

/**
 * PDF結合Fragment
 */
class PdfMergeFragment : Fragment() {

    private var _binding: FragmentPdfMergeBinding? = null
    private val binding get() = _binding!!

    private lateinit var pdfFileAdapter: PdfFileAdapter
    private var outputDirectoryUri: Uri? = null
    private var outputDirectoryName: String? = null
    private lateinit var pdfHelper: PdfHelper
    private val tempFiles = mutableListOf<File>()

    companion object {
        private const val KEY_OUTPUT_DIR_URI = "output_dir_uri"
        private const val KEY_OUTPUT_DIR_NAME = "output_dir_name"
    }

    // ファイル選択用（複数選択対応）
    private val selectFilesLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.clipData?.let { clipData ->
                // 複数ファイル選択
                for (i in 0 until clipData.itemCount) {
                    val uri = clipData.getItemAt(i).uri
                    handleSelectedFile(uri)
                }
            } ?: result.data?.data?.let { uri ->
                // 単一ファイル選択
                handleSelectedFile(uri)
            }
        }
    }

    // 出力先選択用
    private val selectOutputLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                // Fragment がデタッチされている場合は処理しない
                val context = context ?: return@let
                val binding = _binding ?: return@let

                try {
                    // 権限を永続化
                    val takeFlags = result.data?.flags?.and(
                        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    ) ?: 0

                    if (takeFlags != 0) {
                        context.contentResolver.takePersistableUriPermission(uri, takeFlags)
                    }

                    outputDirectoryUri = uri
                    val docFile = DocumentFile.fromTreeUri(context, uri)
                    outputDirectoryName = docFile?.name
                    binding.outputPathText.text = outputDirectoryName ?: uri.toString()
                } catch (e: SecurityException) {
                    Toast.makeText(context, "権限の取得に失敗しました: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPdfMergeBinding.inflate(inflater, container, false)
        return binding.root
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        pdfHelper = PdfHelper(requireContext())

        // 状態を復元
        savedInstanceState?.let {
            outputDirectoryUri = it.getParcelable(KEY_OUTPUT_DIR_URI)
            outputDirectoryName = it.getString(KEY_OUTPUT_DIR_NAME)
        }

        setupRecyclerView()
        setupViews()
        setupButtons()
    }

    private fun setupRecyclerView() {
        pdfFileAdapter = PdfFileAdapter { position ->
            pdfFileAdapter.removeFile(position)
            updateFilesVisibility()
        }

        binding.filesRecyclerView.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = pdfFileAdapter
        }
    }

    private fun setupViews() {
        // 出力先の表示
        binding.outputPathText.text = outputDirectoryName ?: "出力先を選択してください"
        updateFilesVisibility()
    }
    
    private fun setupButtons() {
        // ファイル追加
        binding.addFilesButton.setOnClickListener {
            selectPdfFiles()
        }
        
        // 出力先選択
        binding.selectOutputButton.setOnClickListener {
            selectOutputDirectory()
        }
        
        // 実行ボタン
        binding.executeButton.setOnClickListener {
            executeMerge()
        }
    }
    
    private fun selectPdfFiles() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/pdf"
            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
        }
        selectFilesLauncher.launch(intent)
    }

    private fun selectOutputDirectory() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
        selectOutputLauncher.launch(intent)
    }
    
    private fun handleSelectedFile(uri: Uri) {
        try {
            val inputStream = requireContext().contentResolver.openInputStream(uri)
            val fileName = getFileName(uri) ?: "temp_${System.currentTimeMillis()}.pdf"
            val tempFile = File(requireContext().cacheDir, fileName)

            inputStream?.use { input ->
                tempFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }

            pdfFileAdapter.addFile(tempFile)
            tempFiles.add(tempFile)
            updateFilesVisibility()

        } catch (e: Exception) {
            Toast.makeText(requireContext(), "ファイルの読み込みに失敗しました: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun getFileName(uri: Uri): String? {
        var fileName: String? = null
        try {
            requireContext().contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (nameIndex >= 0 && cursor.moveToFirst()) {
                    fileName = cursor.getString(nameIndex)
                }
            }
        } catch (e: Exception) {
            // クエリ失敗時は無視
        }
        // フォールバック: URIのlastPathSegmentを使用
        return fileName ?: uri.lastPathSegment?.substringAfterLast('/')
    }
    
    private fun updateFilesVisibility() {
        val hasFiles = pdfFileAdapter.itemCount > 0
        binding.filesRecyclerView.visibility = if (hasFiles) View.VISIBLE else View.GONE
        binding.noFilesText.visibility = if (hasFiles) View.GONE else View.VISIBLE
    }
    
    private fun executeMerge() {
        val files = pdfFileAdapter.getFiles()
        
        if (files.isEmpty()) {
            Toast.makeText(requireContext(), "結合するPDFファイルを追加してください", Toast.LENGTH_SHORT).show()
            return
        }
        
        if (files.size < 2) {
            Toast.makeText(requireContext(), "2つ以上のPDFファイルが必要です", Toast.LENGTH_SHORT).show()
            return
        }
        
        val outputFileName = binding.outputFileNameInput.text.toString().trim()
        if (outputFileName.isEmpty()) {
            Toast.makeText(requireContext(), "出力ファイル名を入力してください", Toast.LENGTH_SHORT).show()
            return
        }

        // SAF経由の出力先が必須
        val outputUri = outputDirectoryUri
        if (outputUri == null) {
            Toast.makeText(requireContext(), "出力先フォルダを選択してください", Toast.LENGTH_SHORT).show()
            return
        }

        // 拡張子がない場合は追加
        val fileName = if (outputFileName.endsWith(".pdf", ignoreCase = true)) {
            outputFileName
        } else {
            "$outputFileName.pdf"
        }

        Toast.makeText(requireContext(), "結合中...", Toast.LENGTH_SHORT).show()

        lifecycleScope.launch {
            val result = pdfHelper.mergePdfsToUri(files, outputUri, fileName) { current, total ->
                // 進捗を更新（必要に応じて実装）
            }

            result.onSuccess { uri ->
                val docFile = DocumentFile.fromTreeUri(requireContext(), outputUri)
                Toast.makeText(
                    requireContext(),
                    "結合完了\n保存先: ${docFile?.name ?: "選択したフォルダ"}",
                    Toast.LENGTH_LONG
                ).show()

                // リストをクリア
                pdfFileAdapter.clear()
                updateFilesVisibility()
                // 成功時に一時ファイルをクリーンアップ
                cleanupTempFiles()
            }.onFailure { error ->
                Toast.makeText(
                    requireContext(),
                    "結合に失敗しました: ${error.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun cleanupTempFiles() {
        tempFiles.forEach { file ->
            if (file.exists()) {
                file.delete()
            }
        }
        tempFiles.clear()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outputDirectoryUri?.let {
            outState.putParcelable(KEY_OUTPUT_DIR_URI, it)
        }
        outputDirectoryName?.let {
            outState.putString(KEY_OUTPUT_DIR_NAME, it)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        cleanupTempFiles()
        _binding = null
    }
}

