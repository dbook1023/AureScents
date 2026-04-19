package com.example.aurescents

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import coil.load

class PerfumeAdapter(
    private val items: List<Perfume>,
    private val onItemClick: (Perfume) -> Unit = {}
) : RecyclerView.Adapter<PerfumeAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val name: TextView = view.findViewById(R.id.tvPerfumeName)
        val desc: TextView = view.findViewById(R.id.tvPerfumeDesc)
        val brand: TextView = view.findViewById(R.id.tvBrand)
        val image: ImageView = view.findViewById(R.id.ivPerfume)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_perfume_card, parent, false)
        return ViewHolder(view)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.name.text = item.name
        holder.desc.text = item.shortDescription
        holder.brand.text = item.brand
        holder.image.load(item.imageUrl) {
            crossfade(true)
            placeholder(R.drawable.ic_logo)
        }
        
        holder.itemView.setOnClickListener {
            onItemClick(item)
        }
    }
}