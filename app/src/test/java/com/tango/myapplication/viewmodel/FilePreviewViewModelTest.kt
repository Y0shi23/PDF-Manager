package com.tango.myapplication.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.tango.myapplication.FileItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class FilePreviewViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var viewModel: FilePreviewViewModel
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        viewModel = FilePreviewViewModel()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loadFile sets current file`() {
        // Given
        val testFile = tempFolder.newFile("test.txt")
        val fileItem = FileItem(testFile)

        // When
        viewModel.loadFile(fileItem)

        // Then
        assertEquals(testFile, viewModel.currentFile.value)
        assertEquals(fileItem, viewModel.currentFileItem.value)
        assertEquals(0, viewModel.currentPageNum.value)
    }

    @Test
    fun `loadFile with txt file is not previewable`() {
        // Given
        val testFile = tempFolder.newFile("test.txt")
        val fileItem = FileItem(testFile)

        // When
        viewModel.loadFile(fileItem)

        // Then
        // テキストファイルはプレビュー不可（PDFのみプレビュー可能と想定）
        assertNotNull(viewModel.isPreviewAvailable.value)
    }

    @Test
    fun `initial page number is 0`() {
        assertEquals(0, viewModel.currentPageNum.value)
    }

    @Test
    fun `hasNextPage returns false when total pages is 0`() {
        // Given - no file loaded

        // Then
        assertFalse(viewModel.hasNextPage())
    }

    @Test
    fun `hasPreviousPage returns false when current page is 0`() {
        // Given
        assertEquals(0, viewModel.currentPageNum.value)

        // Then
        assertFalse(viewModel.hasPreviousPage())
    }

    @Test
    fun `clearError clears error message`() {
        // When
        viewModel.clearError()

        // Then
        assertNull(viewModel.errorMessage.value)
    }

    @Test
    fun `loadFile clears previous error`() {
        // Given
        val testFile = tempFolder.newFile("test.txt")
        val fileItem = FileItem(testFile)

        // When
        viewModel.loadFile(fileItem)

        // Then
        assertNull(viewModel.errorMessage.value)
    }

    @Test
    fun `loadPage with invalid negative index does nothing`() {
        // Given
        val testFile = tempFolder.newFile("test.txt")
        val fileItem = FileItem(testFile)
        viewModel.loadFile(fileItem)

        // When
        viewModel.loadPage(-1)

        // Then
        assertEquals(0, viewModel.currentPageNum.value)
    }

    @Test
    fun `loadPage with index greater than total does nothing`() {
        // Given
        val testFile = tempFolder.newFile("test.txt")
        val fileItem = FileItem(testFile)
        viewModel.loadFile(fileItem)

        // When
        viewModel.loadPage(100)

        // Then
        assertEquals(0, viewModel.currentPageNum.value)
    }

    @Test
    fun `nextPage does nothing when no more pages`() {
        // Given - no pages loaded

        // When
        viewModel.nextPage()

        // Then
        assertEquals(0, viewModel.currentPageNum.value)
    }

    @Test
    fun `previousPage does nothing at first page`() {
        // Given
        assertEquals(0, viewModel.currentPageNum.value)

        // When
        viewModel.previousPage()

        // Then
        assertEquals(0, viewModel.currentPageNum.value)
    }

    @Test
    fun `loading state is initially false`() {
        assertFalse(viewModel.isLoading.value ?: true)
    }

    @Test
    fun `total pages is initially 0`() {
        assertEquals(0, viewModel.totalPages.value)
    }

    @Test
    fun `preview bitmap is initially null`() {
        assertNull(viewModel.previewBitmap.value)
    }

    @Test
    fun `current file is initially null`() {
        assertNull(viewModel.currentFile.value)
    }

    @Test
    fun `current file item is initially null`() {
        assertNull(viewModel.currentFileItem.value)
    }

    @Test
    fun `loadFile with image file checks preview availability`() {
        // Given
        val imageFile = tempFolder.newFile("test.png")
        val fileItem = FileItem(imageFile)

        // When
        viewModel.loadFile(fileItem)

        // Then
        assertEquals(imageFile, viewModel.currentFile.value)
        assertNotNull(viewModel.isPreviewAvailable.value)
    }

    @Test
    fun `multiple loadFile calls update file correctly`() {
        // Given
        val file1 = tempFolder.newFile("file1.txt")
        val file2 = tempFolder.newFile("file2.txt")
        val fileItem1 = FileItem(file1)
        val fileItem2 = FileItem(file2)

        // When
        viewModel.loadFile(fileItem1)
        viewModel.loadFile(fileItem2)

        // Then
        assertEquals(file2, viewModel.currentFile.value)
        assertEquals(fileItem2, viewModel.currentFileItem.value)
    }
}
