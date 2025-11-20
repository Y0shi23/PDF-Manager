package com.tango.myapplication.fragment

import com.tango.myapplication.*
import com.tango.myapplication.factory.FileTypeFactory
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.tango.myapplication.databinding.FragmentFilePreviewBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * ファイルプレビュー/詳細表示Fragment
 */
class FilePreviewFragment : Fragment() {
    
    private var _binding: FragmentFilePreviewBinding? = null
    private val binding get() = _binding!!
    
    private var currentFile: File? = null
    private var currentPageNum: Int = 0
    private var totalPages: Int = 0

    companion object {
        private const val KEY_FILE_PATH = "file_path"
        private const val KEY_PAGE_NUM = "page_num"
        private const val KEY_TOTAL_PAGES = "total_pages"

        fun newInstance() = FilePreviewFragment()
    }
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFilePreviewBinding.inflate(inflater, container, false)
        return binding.root
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.openFileButton.setOnClickListener {
            currentFile?.let { openFile(it) }
        }

        binding.prevPageButton.setOnClickListener {
            if (currentPageNum > 0) {
                currentPageNum--
                currentFile?.let { loadPdfPage(it) }
            }
        }

        binding.nextPageButton.setOnClickListener {
            if (currentPageNum < totalPages - 1) {
                currentPageNum++
                currentFile?.let { loadPdfPage(it) }
            }
        }

        // 状態を復元
        savedInstanceState?.let {
            val filePath = it.getString(KEY_FILE_PATH)
            val savedPageNum = it.getInt(KEY_PAGE_NUM, 0)
            val savedTotalPages = it.getInt(KEY_TOTAL_PAGES, 0)

            if (filePath != null) {
                val file = File(filePath)
                if (file.exists()) {
                    currentFile = file
                    currentPageNum = savedPageNum
                    totalPages = savedTotalPages

                    // FileItem を再構築
                    val fileItem = FileItem(file)

                    binding.headerLayout.visibility = View.VISIBLE
                    binding.emptyState.visibility = View.GONE
                    binding.fileName.text = fileItem.name

                    // PDFの場合は保存したページ番号から復元
                    if (FileTypeFactory.isPdfFile(fileItem.name)) {
                        loadPdfPages(file, fileItem, startPage = savedPageNum)
                    } else {
                        showNonPdfPreview(fileItem)
                    }
                    return
                }
            }
        }

        showEmptyState()
    }
    
    /**
     * ファイル情報を表示
     */
    fun showFileInfo(fileItem: FileItem) {
        currentFile = fileItem.file
        
        binding.headerLayout.visibility = View.VISIBLE
        binding.emptyState.visibility = View.GONE
        
        binding.fileName.text = fileItem.name
        
        // PDFの場合は複数ページをプレビュー表示
        if (FileTypeFactory.isPdfFile(fileItem.name)) {
            loadPdfPages(fileItem.file, fileItem)
        } else {
            // 非PDFファイルの場合
            showNonPdfPreview(fileItem)
        }
    }
    
    /**
     * ファイルを外部アプリで開く
     */
    private fun openFile(file: File) {
        try {
            val uri = FileProvider.getUriForFile(
                requireContext(),
                "${requireContext().packageName}.fileprovider",
                file
            )
            
            val mimeType = FileTypeFactory.getMimeType(file)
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
     * 非PDFファイルのプレビュー表示
     */
    private fun showNonPdfPreview(fileItem: FileItem) {
        binding.pageControlLayout.visibility = View.GONE
        binding.pdfPageContainer.visibility = View.GONE
        binding.nonPdfPreviewCard.visibility = View.VISIBLE
        
        binding.fileIcon.text = fileItem.getIconResource()
        binding.fileInfo.text = "${fileItem.getFormattedSize()} • ${fileItem.getFormattedDate()}"
        binding.fileDetails.text = if (fileItem.isDirectory) {
            "${fileItem.file.listFiles()?.size ?: 0}個のアイテム"
        } else {
            fileItem.getFormattedSize()
        }
    }
    
    /**
     * PDFのページをプレビュー表示
     */
    private fun loadPdfPages(file: File, fileItem: FileItem, startPage: Int = 0) {
        binding.pageControlLayout.visibility = View.VISIBLE
        binding.pdfPageContainer.visibility = View.VISIBLE
        binding.nonPdfPreviewCard.visibility = View.GONE

        currentPageNum = startPage

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                totalPages = getPdfPageCount(file)
                binding.fileInfo.text = "${fileItem.getFormattedSize()} • ${totalPages}ページ"

                loadPdfPage(file)
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    _binding?.let {
                        showNonPdfPreview(fileItem)
                    }
                }
            }
        }
    }
    
    /**
     * 現在のページを読み込んで表示
     */
    private fun loadPdfPage(file: File) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val bitmap = renderPdfPage(file, currentPageNum)
                _binding?.let { binding ->
                    if (bitmap != null) {
                        binding.pdfPageImage.setImageBitmap(bitmap)
                    }

                    // ページ番号を更新
                    binding.pageNumberText.text = "${currentPageNum + 1} / $totalPages"

                    // ボタンの有効/無効を更新
                    binding.prevPageButton.isEnabled = currentPageNum > 0
                    binding.nextPageButton.isEnabled = currentPageNum < totalPages - 1
                }
            } catch (e: Exception) {
                // エラー処理
            }
        }
    }
    
    /**
     * PDFのページ数を取得
     */
    private suspend fun getPdfPageCount(file: File): Int = withContext(Dispatchers.IO) {
        try {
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
     * PDFの指定ページをビットマップにレンダリング
     */
    private suspend fun renderPdfPage(file: File, pageNum: Int = 0): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val fileDescriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            val pdfRenderer = PdfRenderer(fileDescriptor)
            
            if (pdfRenderer.pageCount > pageNum) {
                val page = pdfRenderer.openPage(pageNum)
                
                // ビットマップを作成（適切なサイズに調整）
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
     * 空の状態を表示
     */
    fun showEmptyState() {
        binding.headerLayout.visibility = View.GONE
        binding.pageControlLayout.visibility = View.GONE
        binding.pdfPageContainer.visibility = View.GONE
        binding.nonPdfPreviewCard.visibility = View.GONE
        binding.emptyState.visibility = View.VISIBLE
    }
    
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        currentFile?.let {
            outState.putString(KEY_FILE_PATH, it.absolutePath)
            outState.putInt(KEY_PAGE_NUM, currentPageNum)
            outState.putInt(KEY_TOTAL_PAGES, totalPages)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

