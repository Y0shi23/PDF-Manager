package com.tango.myapplication.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.tango.myapplication.FileItem
import com.tango.myapplication.R
import com.tango.myapplication.databinding.ItemFileBinding
import com.tango.myapplication.databinding.ItemFileGridBinding

/**
 * ファイルリストを表示するRecyclerView Adapter
 */
class FileAdapter(
    private val onItemClick: (FileItem) -> Unit,
    private val onItemLongClick: (FileItem) -> Boolean,
    private val onPreviewClick: ((FileItem) -> Unit)? = null
) : RecyclerView.Adapter<FileAdapter.FileViewHolder>() {
    
    companion object {
        const val VIEW_TYPE_LIST = 0
        const val VIEW_TYPE_GRID = 1
    }
    
    private var fileList: List<FileItem> = emptyList()
    private var viewType = VIEW_TYPE_LIST
    
    /**
     * 表示モードを設定
     */
    fun setViewType(type: Int) {
        viewType = type
        notifyDataSetChanged()
    }
    
    /**
     * 現在の表示モードを取得
     */
    fun getViewType(): Int = viewType
    
    override fun getItemViewType(position: Int): Int = viewType
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FileViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == VIEW_TYPE_GRID) {
            val binding = ItemFileGridBinding.inflate(inflater, parent, false)
            FileViewHolder(binding)
        } else {
            val binding = ItemFileBinding.inflate(inflater, parent, false)
            FileViewHolder(binding)
        }
    }
    
    override fun onBindViewHolder(holder: FileViewHolder, position: Int) {
        holder.bind(fileList[position])
    }
    
    override fun getItemCount(): Int = fileList.size
    
    /**
     * ファイルリストを更新
     */
    fun updateFileList(newList: List<FileItem>) {
        val diffCallback = FileDiffCallback(fileList, newList)
        val diffResult = DiffUtil.calculateDiff(diffCallback)
        
        fileList = newList
        diffResult.dispatchUpdatesTo(this)
    }
    
    /**
     * ViewHolder (ViewBinding対応)
     */
    inner class FileViewHolder : RecyclerView.ViewHolder {
        private var listBinding: ItemFileBinding? = null
        private var gridBinding: ItemFileGridBinding? = null
        
        constructor(binding: ItemFileBinding) : super(binding.root) {
            listBinding = binding
        }
        
        constructor(binding: ItemFileGridBinding) : super(binding.root) {
            gridBinding = binding
        }
        
        fun bind(fileItem: FileItem) {
            listBinding?.let { binding ->
                binding.iconText.text = fileItem.getIconResource()
                binding.nameText.text = fileItem.name
                binding.sizeText.text = fileItem.getFormattedSize()
                binding.dateText.text = fileItem.getFormattedDate()
                
                // 選択状態の表示
                binding.root.isActivated = fileItem.isSelected
                
                // プレビューボタンの表示制御（ファイルのみ表示）
                binding.previewButton?.visibility = if (!fileItem.isDirectory && onPreviewClick != null) {
                    View.VISIBLE
                } else {
                    View.GONE
                }
                
                // プレビューボタンのクリックイベント
                binding.previewButton?.setOnClickListener {
                    onPreviewClick?.invoke(fileItem)
                }
                
                // クリックイベント
                binding.root.setOnClickListener {
                    onItemClick(fileItem)
                }
                
                // 長押しイベント
                binding.root.setOnLongClickListener {
                    onItemLongClick(fileItem)
                }
            }
            
            gridBinding?.let { binding ->
                binding.iconText.text = fileItem.getIconResource()
                binding.nameText.text = fileItem.name
                binding.sizeText.text = fileItem.getFormattedSize()
                binding.dateText.text = fileItem.getFormattedDate()
                
                // 選択状態の表示
                binding.root.isActivated = fileItem.isSelected
                
                // プレビューボタンの表示制御（ファイルのみ表示）
                binding.previewButton?.visibility = if (!fileItem.isDirectory && onPreviewClick != null) {
                    View.VISIBLE
                } else {
                    View.GONE
                }
                
                // プレビューボタンのクリックイベント
                binding.previewButton?.setOnClickListener {
                    onPreviewClick?.invoke(fileItem)
                }
                
                // クリックイベント
                binding.root.setOnClickListener {
                    onItemClick(fileItem)
                }
                
                // 長押しイベント
                binding.root.setOnLongClickListener {
                    onItemLongClick(fileItem)
                }
            }
        }
    }
    
    /**
     * DiffUtilコールバック
     */
    private class FileDiffCallback(
        private val oldList: List<FileItem>,
        private val newList: List<FileItem>
    ) : DiffUtil.Callback() {
        
        override fun getOldListSize(): Int = oldList.size
        
        override fun getNewListSize(): Int = newList.size
        
        override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
            return oldList[oldItemPosition].path == newList[newItemPosition].path
        }
        
        override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
            return oldList[oldItemPosition] == newList[newItemPosition]
        }
    }
}

