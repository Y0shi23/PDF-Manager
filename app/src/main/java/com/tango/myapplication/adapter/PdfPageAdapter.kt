package com.tango.myapplication.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.tango.myapplication.PdfPageItem
import com.tango.myapplication.R

/**
 * PDFページ並び替え用のAdapter
 */
class PdfPageAdapter : RecyclerView.Adapter<PdfPageAdapter.ViewHolder>() {
    
    private val pages = mutableListOf<PdfPageItem>()
    
    fun setPages(newPages: List<PdfPageItem>) {
        pages.clear()
        pages.addAll(newPages)
        notifyDataSetChanged()
    }
    
    fun getPages(): List<PdfPageItem> = pages.toList()
    
    fun moveItem(fromPosition: Int, toPosition: Int) {
        if (fromPosition in pages.indices && toPosition in pages.indices) {
            val movedItem = pages.removeAt(fromPosition)
            pages.add(toPosition, movedItem)
            notifyItemMoved(fromPosition, toPosition)
        }
    }
    
    fun removeItem(position: Int) {
        if (position in pages.indices) {
            pages.removeAt(position)
            notifyItemRemoved(position)
        }
    }
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_pdf_page, parent, false)
        return ViewHolder(view)
    }
    
    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(pages[position], position)
    }
    
    override fun getItemCount(): Int = pages.size
    
    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val thumbnailImage: ImageView = itemView.findViewById(R.id.thumbnailImage)
        private val pageNumberText: TextView = itemView.findViewById(R.id.pageNumberText)
        
        fun bind(page: PdfPageItem, position: Int) {
            pageNumberText.text = "ページ ${position + 1}"
            
            if (page.thumbnail != null) {
                thumbnailImage.setImageBitmap(page.thumbnail)
            } else {
                // フォールバック：グレーの背景のみ
                thumbnailImage.setImageDrawable(null)
                thumbnailImage.setBackgroundColor(android.graphics.Color.LTGRAY)
            }
        }
    }
}

