package com.lanza.blocker.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.lanza.blocker.databinding.ItemPhotoBinding
import java.io.File

class PhotoAdapter(
    private val photos: MutableList<File>,
    private val coverFileName: () -> String?,
    private val onClick: (Int) -> Unit
) : RecyclerView.Adapter<PhotoAdapter.VH>() {

    inner class VH(val binding: ItemPhotoBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemPhotoBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val photo = photos[position]
        Glide.with(holder.binding.root).load(photo).centerCrop().into(holder.binding.ivPhoto)

        holder.binding.ivCoverBadge.visibility =
            if (photo.name == coverFileName()) android.view.View.VISIBLE else android.view.View.GONE

        // Singolo tocco: apre il visualizzatore a schermo intero.
        // Il trascinamento (drag & drop) per riordinare è gestito da ItemTouchHelper
        // direttamente in FolderDetailActivity, con la pressione prolungata di default.
        holder.binding.root.setOnClickListener {
            onClick(holder.bindingAdapterPosition)
        }
    }

    override fun getItemCount(): Int = photos.size

    /** Sposta un elemento nella lista, chiamato da ItemTouchHelper durante il trascinamento. */
    fun moveItem(fromPosition: Int, toPosition: Int) {
        val item = photos.removeAt(fromPosition)
        photos.add(toPosition, item)
        notifyItemMoved(fromPosition, toPosition)
    }
}
