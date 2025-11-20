package com.tango.myapplication.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.tango.myapplication.FileManager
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
class FileExplorerViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var viewModel: FileExplorerViewModel
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        viewModel = FileExplorerViewModel()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loadDirectory updates file list`() = runTest {
        // Given
        val testDir = tempFolder.newFolder("testDir")
        File(testDir, "file1.txt").createNewFile()
        File(testDir, "file2.txt").createNewFile()

        // When
        viewModel.loadDirectory(testDir)

        // Then
        assertEquals(testDir, viewModel.currentDirectory.value)
        assertEquals(2, viewModel.fileList.value?.size)
        assertFalse(viewModel.isLoading.value ?: true)
    }

    @Test
    fun `loadDirectory with empty directory`() = runTest {
        // Given
        val emptyDir = tempFolder.newFolder("emptyDir")

        // When
        viewModel.loadDirectory(emptyDir)

        // Then
        assertEquals(emptyDir, viewModel.currentDirectory.value)
        assertEquals(0, viewModel.fileList.value?.size)
    }

    @Test
    fun `changeSortType updates sort and reloads`() = runTest {
        // Given
        val testDir = tempFolder.newFolder("testDir")
        File(testDir, "aaa.txt").createNewFile()
        File(testDir, "zzz.txt").createNewFile()
        viewModel.loadDirectory(testDir)

        // When
        viewModel.changeSortType(FileManager.Companion.SortType.NAME_DESC)

        // Then
        assertEquals(FileManager.Companion.SortType.NAME_DESC, viewModel.sortType.value)
        val files = viewModel.fileList.value
        assertNotNull(files)
        assertEquals(2, files.size)
    }

    @Test
    fun `toggleViewMode switches between list and grid`() {
        // Given
        assertFalse(viewModel.isGridView.value ?: true)

        // When
        viewModel.toggleViewMode()

        // Then
        assertTrue(viewModel.isGridView.value ?: false)

        // When
        viewModel.toggleViewMode()

        // Then
        assertFalse(viewModel.isGridView.value ?: true)
    }

    @Test
    fun `toggleFileSelection adds and removes files`() = runTest {
        // Given
        val testDir = tempFolder.newFolder("testDir")
        val testFile = File(testDir, "test.txt")
        testFile.createNewFile()
        viewModel.loadDirectory(testDir)

        val fileItem = viewModel.fileList.value?.first()
        assertNotNull(fileItem)

        // When - select
        viewModel.toggleFileSelection(fileItem)

        // Then
        assertEquals(1, viewModel.selectedFiles.value?.size)
        assertTrue(viewModel.selectedFiles.value?.contains(fileItem) ?: false)

        // When - deselect
        viewModel.toggleFileSelection(fileItem)

        // Then
        assertEquals(0, viewModel.selectedFiles.value?.size)
    }

    @Test
    fun `clearSelection removes all selections`() = runTest {
        // Given
        val testDir = tempFolder.newFolder("testDir")
        val file1 = File(testDir, "file1.txt")
        val file2 = File(testDir, "file2.txt")
        file1.createNewFile()
        file2.createNewFile()
        viewModel.loadDirectory(testDir)

        viewModel.fileList.value?.forEach {
            viewModel.toggleFileSelection(it)
        }
        assertEquals(2, viewModel.selectedFiles.value?.size)

        // When
        viewModel.clearSelection()

        // Then
        assertEquals(0, viewModel.selectedFiles.value?.size)
    }

    @Test
    fun `navigateUp moves to parent directory`() = runTest {
        // Given
        val parentDir = tempFolder.newFolder("parent")
        val childDir = File(parentDir, "child")
        childDir.mkdir()
        viewModel.loadDirectory(childDir)

        // When
        val result = viewModel.navigateUp()

        // Then
        assertTrue(result)
        assertEquals(parentDir, viewModel.currentDirectory.value)
    }

    @Test
    fun `navigateUp returns false at root`() = runTest {
        // Given - No directory loaded

        // When
        val result = viewModel.navigateUp()

        // Then
        assertFalse(result)
    }

    @Test
    fun `deleteFile removes file and reloads`() = runTest {
        // Given
        val testDir = tempFolder.newFolder("testDir")
        val testFile = File(testDir, "toDelete.txt")
        testFile.createNewFile()
        viewModel.loadDirectory(testDir)

        val fileItem = viewModel.fileList.value?.first()
        assertNotNull(fileItem)

        // When
        viewModel.deleteFile(fileItem)

        // Then
        assertEquals(0, viewModel.fileList.value?.size)
        assertFalse(testFile.exists())
    }

    @Test
    fun `clearError clears error message`() {
        // Given - simulate an error by trying to access private field
        // We'll test the public API
        viewModel.clearError()

        // Then
        assertNull(viewModel.errorMessage.value)
    }

    @Test
    fun `loadDirectory with non-existent directory returns empty list`() = runTest {
        // Given
        val nonExistentDir = File(tempFolder.root, "nonExistent")

        // When
        viewModel.loadDirectory(nonExistentDir)

        // Then
        assertEquals(0, viewModel.fileList.value?.size)
    }

    @Test
    fun `loadDirectory sorts folders before files`() = runTest {
        // Given
        val testDir = tempFolder.newFolder("testDir")
        File(testDir, "aFile.txt").createNewFile()
        File(testDir, "zFolder").mkdir()

        // When
        viewModel.loadDirectory(testDir)

        // Then
        val files = viewModel.fileList.value
        assertNotNull(files)
        assertEquals(2, files.size)
        assertTrue(files[0].isDirectory)
        assertFalse(files[1].isDirectory)
    }
}
