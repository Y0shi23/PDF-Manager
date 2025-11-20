package com.tango.myapplication

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.multipdf.PDFMergerUtility
import com.tom_roush.pdfbox.pdmodel.PDDocument
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * PDF操作用のヘルパークラス
 */
class PdfHelper(private val context: Context) {
    
    init {
        // PDFBoxの初期化
        PDFBoxResourceLoader.init(context)
    }
    
    /**
     * PDFを1ページずつ分割
     */
    suspend fun splitPdfByPage(
        inputFile: File,
        outputDir: File,
        progressCallback: ((Int, Int) -> Unit)? = null
    ): Result<List<File>> = withContext(Dispatchers.IO) {
        try {
            val outputFiles = mutableListOf<File>()
            PDDocument.load(inputFile).use { document ->
                val totalPages = document.numberOfPages

                // 各ページを個別に抽出
                for (i in 0 until totalPages) {
                    PDDocument().use { outputDocument ->
                        outputDocument.addPage(document.getPage(i))

                        val outputFile = File(outputDir, "${inputFile.nameWithoutExtension}_${i + 1}.pdf")
                        outputDocument.save(outputFile)
                        outputFiles.add(outputFile)

                        progressCallback?.invoke(i + 1, totalPages)
                    }
                }
            }
            Result.success(outputFiles)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    /**
     * PDFを指定範囲で分割
     */
    suspend fun splitPdfByRange(
        inputFile: File,
        outputFile: File,
        startPage: Int,
        endPage: Int
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            PDDocument.load(inputFile).use { document ->
                PDDocument().use { outputDocument ->
                    // ページは0から始まるので、1を引く
                    val start = (startPage - 1).coerceAtLeast(0)
                    val end = (endPage - 1).coerceAtMost(document.numberOfPages - 1)

                    for (i in start..end) {
                        outputDocument.addPage(document.getPage(i))
                    }

                    outputDocument.save(outputFile)
                }
            }
            Result.success(outputFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    /**
     * 複数のPDFを結合
     */
    suspend fun mergePdfs(
        inputFiles: List<File>,
        outputFile: File,
        progressCallback: ((Int, Int) -> Unit)? = null
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val merger = PDFMergerUtility()
            
            inputFiles.forEachIndexed { index, file ->
                merger.addSource(file)
                progressCallback?.invoke(index + 1, inputFiles.size)
            }
            
            merger.destinationFileName = outputFile.absolutePath
            merger.mergeDocuments(null)
            
            Result.success(outputFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    /**
     * PDFのページ数を取得
     */
    suspend fun getPageCount(file: File): Result<Int> = withContext(Dispatchers.IO) {
        try {
            PDDocument.load(file).use { document ->
                val pageCount = document.numberOfPages
                Result.success(pageCount)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * PDFを1ページずつ分割（SAF対応版）
     */
    suspend fun splitPdfByPageToUri(
        inputFile: File,
        outputDirUri: Uri,
        progressCallback: ((Int, Int) -> Unit)? = null
    ): Result<List<Uri>> = withContext(Dispatchers.IO) {
        try {
            val outputUris = mutableListOf<Uri>()
            val outputDir = DocumentFile.fromTreeUri(context, outputDirUri)
                ?: return@withContext Result.failure(Exception("出力先ディレクトリにアクセスできません"))

            PDDocument.load(inputFile).use { document ->
                val totalPages = document.numberOfPages

                // 各ページを個別に抽出
                for (i in 0 until totalPages) {
                    val fileName = "${inputFile.nameWithoutExtension}_${i + 1}.pdf"
                    var documentFile: DocumentFile? = null

                    try {
                        // DocumentFileとして作成
                        documentFile = outputDir.createFile("application/pdf", fileName)
                            ?: throw Exception("ファイル作成に失敗しました: $fileName")

                        PDDocument().use { outputDocument ->
                            outputDocument.addPage(document.getPage(i))

                            // 直接 OutputStream へ書き込み
                            context.contentResolver.openOutputStream(documentFile.uri)?.use { output ->
                                outputDocument.save(output)
                            } ?: throw Exception("出力ストリームを開けませんでした")
                        }

                        outputUris.add(documentFile.uri)
                        progressCallback?.invoke(i + 1, totalPages)
                    } catch (e: Exception) {
                        // 書き込み失敗時は作成したファイルを削除
                        documentFile?.delete()
                        throw e
                    }
                }
            }
            Result.success(outputUris)
        } catch (e: SecurityException) {
            Result.failure(Exception("権限エラー: ${e.message}", e))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * PDFを指定範囲で分割（SAF対応版）
     */
    suspend fun splitPdfByRangeToUri(
        inputFile: File,
        outputDirUri: Uri,
        fileName: String,
        startPage: Int,
        endPage: Int
    ): Result<Uri> = withContext(Dispatchers.IO) {
        var documentFile: DocumentFile? = null
        try {
            val outputDir = DocumentFile.fromTreeUri(context, outputDirUri)
                ?: return@withContext Result.failure(Exception("出力先ディレクトリにアクセスできません"))

            // DocumentFileとして作成
            documentFile = outputDir.createFile("application/pdf", fileName)
                ?: throw Exception("ファイル作成に失敗しました: $fileName")

            PDDocument.load(inputFile).use { document ->
                PDDocument().use { outputDocument ->
                    // ページは0から始まるので、1を引く
                    val start = (startPage - 1).coerceAtLeast(0)
                    val end = (endPage - 1).coerceAtMost(document.numberOfPages - 1)

                    for (i in start..end) {
                        outputDocument.addPage(document.getPage(i))
                    }

                    // 直接 OutputStream へ書き込み
                    context.contentResolver.openOutputStream(documentFile.uri)?.use { output ->
                        outputDocument.save(output)
                    } ?: throw Exception("出力ストリームを開けませんでした")
                }
            }

            Result.success(documentFile.uri)
        } catch (e: SecurityException) {
            // 書き込み失敗時は作成したファイルを削除
            documentFile?.delete()
            Result.failure(Exception("権限エラー: ${e.message}", e))
        } catch (e: Exception) {
            // 書き込み失敗時は作成したファイルを削除
            documentFile?.delete()
            Result.failure(e)
        }
    }

    /**
     * 複数のPDFを結合（SAF対応版）
     */
    suspend fun mergePdfsToUri(
        inputFiles: List<File>,
        outputDirUri: Uri,
        fileName: String,
        progressCallback: ((Int, Int) -> Unit)? = null
    ): Result<Uri> = withContext(Dispatchers.IO) {
        var documentFile: DocumentFile? = null
        try {
            val outputDir = DocumentFile.fromTreeUri(context, outputDirUri)
                ?: return@withContext Result.failure(Exception("出力先ディレクトリにアクセスできません"))

            // DocumentFileとして作成
            documentFile = outputDir.createFile("application/pdf", fileName)
                ?: throw Exception("ファイル作成に失敗しました: $fileName")

            val merger = PDFMergerUtility()

            inputFiles.forEachIndexed { index, file ->
                merger.addSource(file)
                progressCallback?.invoke(index + 1, inputFiles.size)
            }

            // 直接 OutputStream へ書き込み
            context.contentResolver.openOutputStream(documentFile.uri)?.use { output ->
                merger.destinationStream = output
                merger.mergeDocuments(null)
            } ?: throw Exception("出力ストリームを開けませんでした")

            Result.success(documentFile.uri)
        } catch (e: SecurityException) {
            // 書き込み失敗時は作成したファイルを削除
            documentFile?.delete()
            Result.failure(Exception("権限エラー: ${e.message}", e))
        } catch (e: Exception) {
            // 書き込み失敗時は作成したファイルを削除
            documentFile?.delete()
            Result.failure(e)
        }
    }
}

