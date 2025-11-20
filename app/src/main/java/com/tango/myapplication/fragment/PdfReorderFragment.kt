package com.tango.myapplication.fragment

import com.tango.myapplication.*
import com.tango.myapplication.adapter.PdfPageAdapter
import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.documentfile.provider.DocumentFile
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import com.tango.myapplication.databinding.FragmentPdfReorderBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * PDF並び替えFragment（ページ単位）
 */
class PdfReorderFragment : Fragment() {
    
    private var _binding: FragmentPdfReorderBinding? = null
    private val binding get() = _binding!!
    
    private lateinit var pageAdapter: PdfPageAdapter
    private var selectedPdfFile: File? = null
    private var outputDirectoryUri: Uri? = null
    private var outputDirectoryName: String? = null
    private val tempFiles = mutableListOf<File>()
    
    // ファイル選択ランチャー
    private val selectFileLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                loadPdfFromUri(uri)
            }
        }
    }
    
    // 出力先選択ランチャー
    private val selectOutputLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                // Fragment がデタッチされている場合は処理しない
                val context = context ?: return@let
                val binding = _binding ?: return@let

                try {
                    // インテントが実際に付与した権限フラグのみを取得
                    val takeFlags = result.data?.flags?.and(
                        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    ) ?: 0

                    // 権限がある場合のみ永続化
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
        _binding = FragmentPdfReorderBinding.inflate(inflater, container, false)
        return binding.root
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        setupRecyclerView()
        setupButtons()
        updateUI()

        binding.outputPathText.text = outputDirectoryName ?: "出力先を選択してください"
    }
    
    private fun setupRecyclerView() {
        pageAdapter = PdfPageAdapter()
        
        // グリッド表示（初期値）
        binding.pagesRecyclerView.layoutManager = GridLayoutManager(requireContext(), 1)
        binding.pagesRecyclerView.adapter = pageAdapter
        
        // ビューのサイズが確定した後に列数を調整
        binding.pagesRecyclerView.viewTreeObserver.addOnGlobalLayoutListener {
            updateGridSpanCount()
        }
        
        // ドラッグ&ドロップを有効化
        val itemTouchHelper = ItemTouchHelper(object : ItemTouchHelper.SimpleCallback(
            ItemTouchHelper.UP or ItemTouchHelper.DOWN or ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT,
            0
        ) {
            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean {
                val fromPosition = viewHolder.adapterPosition
                val toPosition = target.adapterPosition
                
                // アダプター内でアイテムを移動
                pageAdapter.moveItem(fromPosition, toPosition)
                
                return true
            }
            
            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                // スワイプは使用しない
            }
        })
        
        itemTouchHelper.attachToRecyclerView(binding.pagesRecyclerView)
    }
    
    private fun setupButtons() {
        binding.selectInputButton.setOnClickListener {
            selectPdfFile()
        }
        
        binding.selectOutputButton.setOnClickListener {
            selectOutputDirectory()
        }
        
        binding.executeButton.setOnClickListener {
            executeReorder()
        }
    }
    
    private fun selectPdfFile() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            type = "application/pdf"
            addCategory(Intent.CATEGORY_OPENABLE)
        }
        selectFileLauncher.launch(intent)
    }
    
    private fun loadPdfFromUri(uri: Uri) {
        lifecycleScope.launch {
            try {
                // 以前の一時ファイルを削除
                selectedPdfFile?.let { oldFile ->
                    if (oldFile.exists()) {
                        oldFile.delete()
                        tempFiles.remove(oldFile)
                    }
                }

                // 一時ファイルにコピー
                val tempFile = File(requireContext().cacheDir, "temp_reorder_${System.currentTimeMillis()}.pdf")
                requireContext().contentResolver.openInputStream(uri)?.use { input ->
                    tempFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }

                selectedPdfFile = tempFile
                tempFiles.add(tempFile)
                binding.selectedFileText.text = tempFile.name

                // PDFページを読み込み
                loadPdfPages(tempFile)

            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(requireContext(), "PDFの読み込みに失敗しました: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    
    private suspend fun loadPdfPages(file: File) = withContext(Dispatchers.IO) {
        try {
            val pages = mutableListOf<PdfPageItem>()
            val fileDescriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            val pdfRenderer = PdfRenderer(fileDescriptor)
            
            val pageCount = pdfRenderer.pageCount
            
            // 各ページのサムネイルを生成
            for (i in 0 until pageCount) {
                val page = pdfRenderer.openPage(i)
                
                // サムネイルサイズを計算
                val thumbnailWidth = 200
                val thumbnailHeight = (page.height.toFloat() / page.width.toFloat() * thumbnailWidth).toInt()
                
                val bitmap = Bitmap.createBitmap(
                    thumbnailWidth,
                    thumbnailHeight,
                    Bitmap.Config.ARGB_8888
                )
                
                bitmap.eraseColor(android.graphics.Color.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                
                pages.add(PdfPageItem(i, bitmap))
                
                page.close()
            }
            
            pdfRenderer.close()
            fileDescriptor.close()
            
            withContext(Dispatchers.Main) {
                pageAdapter.setPages(pages)
                updateUI()
                Toast.makeText(requireContext(), "${pageCount}ページ読み込みました", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            withContext(Dispatchers.Main) {
                Toast.makeText(requireContext(), "ページの読み込みに失敗しました: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun selectOutputDirectory() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
        selectOutputLauncher.launch(intent)
    }
    
    private fun executeReorder() {
        val pages = pageAdapter.getPages()
        val inputFile = selectedPdfFile
        
        if (inputFile == null) {
            Toast.makeText(requireContext(), "PDFファイルを選択してください", Toast.LENGTH_SHORT).show()
            return
        }
        
        if (pages.isEmpty()) {
            Toast.makeText(requireContext(), "ページがありません", Toast.LENGTH_SHORT).show()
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

        binding.executeButton.isEnabled = false
        binding.executeButton.text = "処理中..."

        lifecycleScope.launch {
            try {
                // ページ番号のリストを作成
                val pageNumbers = pages.map { it.pageNumber }

                // SAF経由で保存
                val result = reorderPdfPagesWithSaf(inputFile, outputUri, outputFileName, pageNumbers)

                withContext(Dispatchers.Main) {
                    result.fold(
                        onSuccess = { message ->
                            Toast.makeText(requireContext(), "並び替えが完了しました！\n$message", Toast.LENGTH_LONG).show()
                            // リセット
                            binding.selectedFileText.text = "ファイルが選択されていません"
                            pageAdapter.setPages(emptyList())
                            updateUI()
                            // 成功時に一時ファイルをクリーンアップ
                            cleanupTempFiles()
                        },
                        onFailure = { error ->
                            Toast.makeText(requireContext(), "エラー: ${error.message}", Toast.LENGTH_LONG).show()
                        }
                    )

                    binding.executeButton.isEnabled = true
                    binding.executeButton.text = "🚀 実行"
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(requireContext(), "エラーが発生しました: ${e.message}", Toast.LENGTH_SHORT).show()
                    binding.executeButton.isEnabled = true
                    binding.executeButton.text = "🚀 実行"
                }
            }
        }
    }
    
    private suspend fun reorderPdfPagesWithSaf(
        inputFile: File,
        outputDirUri: Uri,
        outputFileName: String,
        pageOrder: List<Int>
    ): Result<String> {
        // IO ディスパッチャに入る前に Context を取得
        val context = requireContext().applicationContext
        val contentResolver = context.contentResolver

        return withContext(Dispatchers.IO) {
            try {
                com.tom_roush.pdfbox.pdmodel.PDDocument.load(inputFile).use { document ->
                    com.tom_roush.pdfbox.pdmodel.PDDocument().use { outputDocument ->
                        // 指定された順序でページを追加
                        for (pageNum in pageOrder) {
                            if (pageNum < document.numberOfPages) {
                                outputDocument.addPage(document.getPage(pageNum))
                            }
                        }

                        // DocumentFile を使用して出力先を取得
                        val outputDir = DocumentFile.fromTreeUri(context, outputDirUri)
                        if (outputDir == null || !outputDir.isDirectory) {
                            return@withContext Result.failure(Exception("無効な出力ディレクトリです"))
                        }

                        // ファイル名に .pdf 拡張子を追加（必要な場合）
                        val fileName = if (outputFileName.endsWith(".pdf", ignoreCase = true)) {
                            outputFileName
                        } else {
                            "$outputFileName.pdf"
                        }

                        // 新しいファイルを作成
                        val outputFile = outputDir.createFile("application/pdf", fileName)
                        if (outputFile == null) {
                            return@withContext Result.failure(Exception("ファイルの作成に失敗しました"))
                        }

                        // ContentResolver を使用して書き込み
                        contentResolver.openOutputStream(outputFile.uri)?.use { outputStream ->
                            outputDocument.save(outputStream)
                        } ?: return@withContext Result.failure(Exception("ファイルへの書き込みに失敗しました"))

                        Result.success(outputFile.name ?: fileName)
                    }
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }
    
    private fun updateUI() {
        val pages = pageAdapter.getPages()
        if (pages.isEmpty()) {
            binding.pagesRecyclerView.visibility = View.GONE
            binding.noPagesText.visibility = View.VISIBLE
        } else {
            binding.pagesRecyclerView.visibility = View.VISIBLE
            binding.noPagesText.visibility = View.GONE
        }
    }
    
    /**
     * RecyclerViewの実際の幅に基づいて列数を更新
     */
    private fun updateGridSpanCount() {
        val recyclerViewWidth = binding.pagesRecyclerView.width
        if (recyclerViewWidth <= 0) return
        
        val displayMetrics = resources.displayMetrics
        val density = displayMetrics.density
        
        // RecyclerViewの実際の幅をdpに変換
        val recyclerViewWidthDp = recyclerViewWidth / density
        
        // アイテムの最小幅（dp）
        val itemMinWidthDp = 120f
        
        // 余白を考慮（padding等）
        val paddingDp = 32f
        val availableWidthDp = recyclerViewWidthDp - paddingDp
        
        // 列数を計算（最小1列）
        val newSpanCount = (availableWidthDp / itemMinWidthDp).toInt().coerceAtLeast(1).coerceAtMost(4)
        
        // 現在の列数と異なる場合のみ更新
        val layoutManager = binding.pagesRecyclerView.layoutManager as? GridLayoutManager
        if (layoutManager?.spanCount != newSpanCount) {
            layoutManager?.spanCount = newSpanCount
        }
    }
    
    private fun cleanupTempFiles() {
        tempFiles.forEach { file ->
            if (file.exists()) {
                file.delete()
            }
        }
        tempFiles.clear()
        selectedPdfFile = null
    }

    override fun onDestroyView() {
        super.onDestroyView()
        cleanupTempFiles()
        _binding = null
    }
}
