package com.tango.myapplication

import android.content.Context
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * PdfHelper のユニットテスト
 *
 * Robolectric を使用して Android Context が必要な機能をテストします。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29])
class PdfHelperTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var context: Context
    private lateinit var pdfHelper: PdfHelper
    private lateinit var testPdfFile: File

    @Before
    fun setup() {
        MockitoAnnotations.openMocks(this)

        // Robolectric の Context を取得
        context = RuntimeEnvironment.getApplication()

        // PDFBox を初期化
        PDFBoxResourceLoader.init(context)

        // PdfHelper のインスタンスを作成
        pdfHelper = PdfHelper(context)

        // テスト用のPDFファイルを作成
        testPdfFile = tempFolder.newFile("test.pdf")
        createTestPdf(testPdfFile, pageCount = 5)
    }

    /**
     * テスト用のPDFファイルを作成
     */
    private fun createTestPdf(file: File, pageCount: Int) {
        PDDocument().use { document ->
            repeat(pageCount) {
                document.addPage(PDPage())
            }
            document.save(file)
        }
    }

    @Test
    fun `getPageCount returns correct page count`() = runBlocking {
        val result = pdfHelper.getPageCount(testPdfFile)

        assertTrue(result.isSuccess)
        assertEquals(5, result.getOrNull())
    }

    @Test
    fun `getPageCount fails for non-existent file`() = runBlocking {
        val nonExistentFile = File(tempFolder.root, "nonexistent.pdf")
        val result = pdfHelper.getPageCount(nonExistentFile)

        assertTrue(result.isFailure)
        assertNotNull(result.exceptionOrNull())
    }

    @Test
    fun `getPageCount fails for invalid PDF file`() = runBlocking {
        val invalidFile = tempFolder.newFile("invalid.pdf")
        invalidFile.writeText("This is not a valid PDF")

        val result = pdfHelper.getPageCount(invalidFile)

        assertTrue(result.isFailure)
        assertNotNull(result.exceptionOrNull())
    }

    @Test
    fun `splitPdfByPage creates correct number of files`() = runBlocking {
        val outputDir = tempFolder.newFolder("split_output")
        val result = pdfHelper.splitPdfByPage(testPdfFile, outputDir)

        assertTrue(result.isSuccess)
        val outputFiles = result.getOrNull()
        assertNotNull(outputFiles)
        assertEquals(5, outputFiles.size)

        // 各ファイルが存在し、1ページずつ含まれることを確認
        outputFiles.forEach { file ->
            assertTrue(file.exists())
            assertTrue(file.length() > 0)

            val pageCountResult = pdfHelper.getPageCount(file)
            assertEquals(1, pageCountResult.getOrNull())
        }
    }

    @Test
    fun `splitPdfByPage with progress callback`() = runBlocking {
        val outputDir = tempFolder.newFolder("split_output_progress")
        var lastProgress = 0
        var lastTotal = 0

        val result = pdfHelper.splitPdfByPage(testPdfFile, outputDir) { current, total ->
            lastProgress = current
            lastTotal = total
        }

        assertTrue(result.isSuccess)
        assertEquals(5, lastProgress)
        assertEquals(5, lastTotal)
    }

    @Test
    fun `splitPdfByRange creates file with correct page range`() = runBlocking {
        val outputFile = File(tempFolder.root, "range_output.pdf")
        val result = pdfHelper.splitPdfByRange(testPdfFile, outputFile, startPage = 2, endPage = 4)

        assertTrue(result.isSuccess)
        assertTrue(outputFile.exists())

        // 出力ファイルのページ数を確認（2ページ目から4ページ目 = 3ページ）
        val pageCountResult = pdfHelper.getPageCount(outputFile)
        assertEquals(3, pageCountResult.getOrNull())
    }

    @Test
    fun `splitPdfByRange handles invalid range gracefully`() = runBlocking {
        val outputFile = File(tempFolder.root, "invalid_range.pdf")

        // 範囲外のページ番号を指定（5ページしかないのに10ページ目まで）
        val result = pdfHelper.splitPdfByRange(testPdfFile, outputFile, startPage = 1, endPage = 10)

        assertTrue(result.isSuccess)

        // 実際には1〜5ページが抽出されるはず
        val pageCountResult = pdfHelper.getPageCount(outputFile)
        assertEquals(5, pageCountResult.getOrNull())
    }

    @Test
    fun `mergePdfs combines multiple PDFs correctly`() = runBlocking {
        // 複数のテストPDFを作成
        val pdf1 = tempFolder.newFile("pdf1.pdf")
        val pdf2 = tempFolder.newFile("pdf2.pdf")
        val pdf3 = tempFolder.newFile("pdf3.pdf")

        createTestPdf(pdf1, pageCount = 2)
        createTestPdf(pdf2, pageCount = 3)
        createTestPdf(pdf3, pageCount = 1)

        val outputFile = File(tempFolder.root, "merged.pdf")
        val result = pdfHelper.mergePdfs(listOf(pdf1, pdf2, pdf3), outputFile)

        assertTrue(result.isSuccess)
        assertTrue(outputFile.exists())

        // 結合後のページ数を確認（2 + 3 + 1 = 6ページ）
        val pageCountResult = pdfHelper.getPageCount(outputFile)
        assertEquals(6, pageCountResult.getOrNull())
    }

    @Test
    fun `mergePdfs with progress callback`() = runBlocking {
        val pdf1 = tempFolder.newFile("pdf1_progress.pdf")
        val pdf2 = tempFolder.newFile("pdf2_progress.pdf")

        createTestPdf(pdf1, pageCount = 2)
        createTestPdf(pdf2, pageCount = 3)

        var lastProgress = 0
        var lastTotal = 0

        val outputFile = File(tempFolder.root, "merged_progress.pdf")
        val result = pdfHelper.mergePdfs(listOf(pdf1, pdf2), outputFile) { current, total ->
            lastProgress = current
            lastTotal = total
        }

        assertTrue(result.isSuccess)
        assertEquals(2, lastProgress)
        assertEquals(2, lastTotal)
    }

    @Test
    fun `mergePdfs with empty list fails`() = runBlocking {
        val outputFile = File(tempFolder.root, "empty_merge.pdf")
        val result = pdfHelper.mergePdfs(emptyList(), outputFile)

        // 空のリストでマージしようとすると失敗するはず
        assertTrue(result.isFailure)
        assertNotNull(result.exceptionOrNull())
    }

    @Test
    fun `splitPdfByPage fails for non-existent file`() = runBlocking {
        val nonExistentFile = File(tempFolder.root, "nonexistent.pdf")
        val outputDir = tempFolder.newFolder("split_fail")

        val result = pdfHelper.splitPdfByPage(nonExistentFile, outputDir)

        assertTrue(result.isFailure)
        assertNotNull(result.exceptionOrNull())
    }
}
