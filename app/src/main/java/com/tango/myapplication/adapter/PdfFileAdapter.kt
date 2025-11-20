package com.tango.myapplication.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.tango.myapplication.R
import java.io.File

/**
 * PDFファイルリスト用のAdapter
 */
class PdfFileAdapter(
    private val onRemove: (Int) -> Unit
) : RecyclerView.Adapter<PdfFileAdapter.ViewHolder>() {
    
    private val files = mutableListOf<File>()
    
    fun addFile(file: File) {
        files.add(file)
        notifyItemInserted(files.size - 1)
    }
    
    fun removeFile(position: Int) {
        if (position in files.indices) {
            files.removeAt(position)
            notifyItemRemoved(position)
        }
    }
    
    fun getFiles(): List<File> = files.toList()
    
    fun clear() {
        val size = files.size
        files.clear()
        notifyItemRangeRemoved(0, size)
    }
    
    fun moveItem(fromPosition: Int, toPosition: Int) {
        if (fromPosition in files.indices && toPosition in files.indices) {
            val movedItem = files.removeAt(fromPosition)
            files.add(toPosition, movedItem)
            notifyItemMoved(fromPosition, toPosition)
        }
    }
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_pdf_file, parent, false)
        return ViewHolder(view)
    }
    
    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(files[position], position)
    }
    
    override fun getItemCount(): Int = files.size
    
    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val fileNameText: TextView = itemView.findViewById(R.id.fileNameText)
        private val removeButton: ImageButton = itemView.findViewById(R.id.removeButton)
        
        fun bind(file: File, position: Int) {
            fileNameText.text = file.name
            removeButton.setOnClickListener {
                onRemove(position)
            }
        }
    }
}



