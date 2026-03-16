package com.tango.myapplication

import com.tango.myapplication.fragment.CoffeeShopFragment
import com.tango.myapplication.fragment.FileExplorerFragment
import com.tango.myapplication.fragment.FilePreviewFragment
import com.tango.myapplication.fragment.PdfToolsFragment
import android.annotation.SuppressLint
import android.content.res.Configuration
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.bottomnavigation.BottomNavigationView

/**
 * ファイルエクスプローラー & PDF編集ツールのメインActivity
 */
class MainActivity : AppCompatActivity(), FileSelectionListener {

    private var bottomNavigation: BottomNavigationView? = null
    private var isThreePaneLayout = false
    private var previewFragment: FilePreviewFragment? = null
    
    // ドラッグ可能な区切りバー用の変数
    private var leftPane: FrameLayout? = null
    private var rightPane: FrameLayout? = null
    private var dividerLeft: View? = null
    private var dividerRight: View? = null
    private var isDraggingLeft = false
    private var isDraggingRight = false
    private var lastX = 0f

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // 3ペインレイアウトかどうかを判定
        isThreePaneLayout = findViewById<android.view.View>(R.id.left_pane) != null
        
        if (isThreePaneLayout) {
            setupThreePaneLayout(savedInstanceState)
        } else {
            setupSinglePaneLayout(savedInstanceState)
        }
    }
    
    /**
     * 3ペインレイアウトのセットアップ（タブレット横向き）
     */
    @SuppressLint("ClickableViewAccessibility")
    private fun setupThreePaneLayout(savedInstanceState: Bundle?) {
        if (savedInstanceState == null) {
            // 左ペイン: ファイルエクスプローラー
            val fileExplorerFragment = FileExplorerFragment()
            supportFragmentManager.beginTransaction()
                .replace(R.id.file_explorer_container, fileExplorerFragment)
                .commit()
            
            // 中央ペイン: PDF編集ツール
            supportFragmentManager.beginTransaction()
                .replace(R.id.pdf_tools_container, PdfToolsFragment())
                .commit()
            
            // 右ペイン: プレビュー
            previewFragment = FilePreviewFragment.newInstance()
            supportFragmentManager.beginTransaction()
                .replace(R.id.preview_container, previewFragment!!)
                .commit()
        }
        
        // ドラッグ可能な区切りバーのセットアップ
        leftPane = findViewById(R.id.left_pane)
        rightPane = findViewById(R.id.right_pane)
        dividerLeft = findViewById(R.id.divider_left)
        dividerRight = findViewById(R.id.divider_right)
        
        setupDraggableDivider(dividerLeft, true)
        setupDraggableDivider(dividerRight, false)
    }
    
    /**
     * ドラッグ可能な区切りバーのセットアップ
     */
    @SuppressLint("ClickableViewAccessibility")
    private fun setupDraggableDivider(divider: View?, isLeft: Boolean) {
        divider?.setOnTouchListener { view, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    if (isLeft) {
                        isDraggingLeft = true
                    } else {
                        isDraggingRight = true
                    }
                    lastX = event.rawX
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    if ((isLeft && isDraggingLeft) || (!isLeft && isDraggingRight)) {
                        val deltaX = event.rawX - lastX
                        lastX = event.rawX
                        
                        if (isLeft) {
                            // 左の区切りバー：左ペインの幅を調整
                            val newWidth = (leftPane?.width ?: 0) + deltaX.toInt()
                            val minWidth = 200  // 最小200dp
                            val maxWidth = 800  // 最大800dp
                            val constrainedWidth = newWidth.coerceIn(minWidth, maxWidth)
                            
                            leftPane?.layoutParams = leftPane?.layoutParams?.apply {
                                width = constrainedWidth
                            }
                            leftPane?.requestLayout()
                        } else {
                            // 右の区切りバー：右ペインの幅を調整（プレビューは大きめに）
                            val newWidth = (rightPane?.width ?: 0) - deltaX.toInt()
                            val minWidth = 250  // 最小250dp（プレビュー用に広く）
                            val maxWidth = 1500  // 最大1500dp（プレビューを大きく表示可能）
                            val constrainedWidth = newWidth.coerceIn(minWidth, maxWidth)
                            
                            rightPane?.layoutParams = rightPane?.layoutParams?.apply {
                                width = constrainedWidth
                            }
                            rightPane?.requestLayout()
                        }
                    }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (isLeft) {
                        isDraggingLeft = false
                    } else {
                        isDraggingRight = false
                    }
                    true
                }
                else -> false
            }
        }
    }
    
    /**
     * ファイル選択時のコールバック（3ペインレイアウト用）
     */
    override fun onFileSelected(fileItem: FileItem) {
        previewFragment?.showFileInfo(fileItem)
    }
    
    /**
     * 3ペインレイアウトかどうかを取得
     */
    fun isThreePaneMode(): Boolean = isThreePaneLayout
    
    /**
     * シングルペインレイアウトのセットアップ（スマートフォン・タブレット縦向き）
     */
    private fun setupSinglePaneLayout(savedInstanceState: Bundle?) {
        bottomNavigation = findViewById(R.id.bottomNavigation)
        
        // 初回起動時にFileExplorerFragmentを表示
        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, FileExplorerFragment())
                .commit()
        }
        
        // BottomNavigationのリスナー設定
        setupBottomNavigation()
    }
    
    private fun setupBottomNavigation() {
        bottomNavigation?.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_file_explorer -> {
                    supportFragmentManager.beginTransaction()
                        .replace(R.id.fragment_container, FileExplorerFragment())
                        .commit()
                    true
                }
                R.id.nav_pdf_tools -> {
                    supportFragmentManager.beginTransaction()
                        .replace(R.id.fragment_container, PdfToolsFragment())
                        .commit()
                    true
                }
                R.id.nav_coffee_shop -> {
                    supportFragmentManager.beginTransaction()
                        .replace(R.id.fragment_container, CoffeeShopFragment())
                        .commit()
                    true
                }
                else -> false
            }
        }
        
        // 初期選択
        bottomNavigation?.selectedItemId = R.id.nav_file_explorer
    }
}