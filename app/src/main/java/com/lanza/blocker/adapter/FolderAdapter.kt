package com.lanza.blocker.adapter

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.lanza.blocker.databinding.ItemFolderBinding
import com.lanza.blocker.model.FolderMeta
import com.lanza.blocker.storage.VaultRepository

class FolderAdapter(
    private val context: Context,
    private val items: MutableList<FolderMeta>,
    private val onClick: (FolderMeta) -> Unit,
    private val onMenuClick: (FolderMeta) -> Unit
) : RecyclerView.Adapter<FolderAdapter.VH>() {

    // Lista completa non filtrata, usata come sorgente per la ricerca
    private val allItems = mutableListOf<FolderMeta>()

    inner class VH(val binding: ItemFolderBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemFolderBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val folder = items[position]
        holder.binding.tvName.text = folder.name

        val coverFile = VaultRepository.getCoverFile(context, folder)
        if (coverFile != null) {
            Glide.with(context).load(coverFile).centerCrop().into(holder.binding.ivCover)
        } else {
            holder.binding.ivCover.setImageResource(android.R.drawable.ic_menu_gallery)
        }

        holder.binding.root.setOnClickListener { onClick(folder) }
        holder.binding.btnMenu.setOnClickListener { onMenuClick(folder) }
    }

    override fun getItemCount(): Int = items.size

    fun submitList(newItems: List<FolderMeta>) {
        allItems.clear()
        allItems.addAll(newItems)
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    /** Filtra le cartelle visibili in base al nome, senza perdere la lista completa. */
    fun filter(query: String) {
        val filtered = if (query.isBlank()) {
            allItems
        } else {
            allItems.filter { it.name.contains(query, ignoreCase = true) }
        }
        items.clear()
        items.addAll(filtered)
        notifyDataSetChanged()
    }
}
