package com.tango.myapplication.fragment

import com.tango.myapplication.*
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.view.LayoutInflater
import android.view.ViewGroup
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.documentfile.provider.DocumentFile
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.tango.myapplication.databinding.FragmentPdfSplitBinding
import kotlinx.coroutines.launch
import java.io.File

/**
 * PDF分割Fragment
 */
class PdfSplitFragment : Fragment() {

    private var _binding: FragmentPdfSplitBinding? = null
    private val binding get() = _binding!!

    private var selectedFile: File? = null
    private var outputDirectoryUri: Uri? = null
    private var outputDirectoryName: String? = null
    private lateinit var pdfHelper: PdfHelper
    private val tempFiles = mutableListOf<File>()

    companion object {
        private const val KEY_OUTPUT_DIR_URI = "output_dir_uri"
        private const val KEY_OUTPUT_DIR_NAME = "output_dir_name"
    }

    // ファイル選択用
    private val selectFileLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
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
        _binding = FragmentPdfSplitBinding.inflate(inflater, container, false)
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

        setupViews()
        setupButtons()
    }

    private fun setupViews() {
        // 出力先の表示
        binding.outputPathText.text = outputDirectoryName ?: "出力先を選択してください"

        // ラジオボタンのリスナー
        binding.splitTypeRadioGroup.setOnCheckedChangeListener { _, checkedId ->
            when (checkedId) {
                R.id.splitByPageRadio -> {
                    binding.rangeInputLayout.visibility = View.GONE
                }
                R.id.splitByRangeRadio -> {
                    binding.rangeInputLayout.visibility = View.VISIBLE
                }
            }
        }
    }
    
    private fun setupButtons() {
        // 入力ファイル選択
        binding.selectInputButton.setOnClickListener {
            selectPdfFile()
        }
        
        // 出力先選択
        binding.selectOutputButton.setOnClickListener {
            selectOutputDirectory()
        }
        
        // 実行ボタン
        binding.executeButton.setOnClickListener {
            executeSplit()
        }
    }
    
    private fun selectPdfFile() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/pdf"
        }
        selectFileLauncher.launch(intent)
    }

    private fun selectOutputDirectory() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
        selectOutputLauncher.launch(intent)
    }
    
    private fun handleSelectedFile(uri: Uri) {
        try {
            // URIからファイルにコピー
            val inputStream = requireContext().contentResolver.openInputStream(uri)
            val fileName = getFileName(uri) ?: "temp_${System.currentTimeMillis()}.pdf"
            val tempFile = File(requireContext().cacheDir, fileName)

            inputStream?.use { input ->
                tempFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }

            // 以前の一時ファイルを削除
            selectedFile?.let { oldFile ->
                if (oldFile.exists()) {
                    oldFile.delete()
                    tempFiles.remove(oldFile)
                }
            }

            selectedFile = tempFile
            tempFiles.add(tempFile)
            binding.selectedFileText.text = "選択: $fileName"

        } catch (e: Exception) {
            Toast.makeText(requireContext(), "ファイルの読み込みに失敗しました", Toast.LENGTH_SHORT).show()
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
    
    private fun executeSplit() {
        val file = selectedFile
        if (file == null) {
            Toast.makeText(requireContext(), "PDFファイルを選択してください", Toast.LENGTH_SHORT).show()
            return
        }

        // SAF経由の出力先が必須
        if (outputDirectoryUri == null) {
            Toast.makeText(requireContext(), "出力先フォルダを選択してください", Toast.LENGTH_SHORT).show()
            return
        }

        val isSplitByPage = binding.splitByPageRadio.isChecked

        if (isSplitByPage) {
            splitByPage(file)
        } else {
            splitByRange(file)
        }
    }
    
    private fun splitByPage(file: File) {
        showProgressDialog("分割中...")

        val outputUri = outputDirectoryUri ?: return

        lifecycleScope.launch {
            val result = pdfHelper.splitPdfByPageToUri(file, outputUri) { current, total ->
                // 進捗を更新（必要に応じて実装）
            }

            result.onSuccess { uris ->
                val docFile = DocumentFile.fromTreeUri(requireContext(), outputUri)
                Toast.makeText(
                    requireContext(),
                    "分割完了: ${uris.size}ファイル作成\n保存先: ${docFile?.name ?: "選択したフォルダ"}",
                    Toast.LENGTH_LONG
                ).show()
                // 成功時に一時ファイルをクリーンアップ
                cleanupTempFiles()
            }.onFailure { error ->
                Toast.makeText(
                    requireContext(),
                    "分割に失敗しました: ${error.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun splitByRange(file: File) {
        val startPage = binding.startPageInput.text.toString().toIntOrNull()
        val endPage = binding.endPageInput.text.toString().toIntOrNull()

        if (startPage == null || endPage == null) {
            Toast.makeText(requireContext(), "ページ範囲を入力してください", Toast.LENGTH_SHORT).show()
            return
        }

        if (startPage > endPage) {
            Toast.makeText(requireContext(), "開始ページは終了ページより小さい必要があります", Toast.LENGTH_SHORT).show()
            return
        }

        val outputUri = outputDirectoryUri ?: return

        showProgressDialog("分割中...")

        val fileName = "${file.nameWithoutExtension}_${startPage}-${endPage}.pdf"

        lifecycleScope.launch {
            val result = pdfHelper.splitPdfByRangeToUri(file, outputUri, fileName, startPage, endPage)

            result.onSuccess { uri ->
                val docFile = DocumentFile.fromTreeUri(requireContext(), outputUri)
                Toast.makeText(
                    requireContext(),
                    "分割完了\n保存先: ${docFile?.name ?: "選択したフォルダ"}",
                    Toast.LENGTH_LONG
                ).show()
                // 成功時に一時ファイルをクリーンアップ
                cleanupTempFiles()
            }.onFailure { error ->
                Toast.makeText(
                    requireContext(),
                    "分割に失敗しました: ${error.message}",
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
        selectedFile = null
    }

    private fun showProgressDialog(message: String) {
        // 簡易的にトーストで表示（実際はProgressDialogやSnackbarを使用）
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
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

