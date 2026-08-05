package com.lanza.blocker.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.lanza.blocker.databinding.ItemPhotoPageBinding
import java.io.File

class PhotoPagerAdapter(
    private val photos: List<File>,
    private val onSingleTap: () -> Unit
) : RecyclerView.Adapter<PhotoPagerAdapter.VH>() {

    inner class VH(val binding: ItemPhotoPageBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemPhotoPageBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val imageView = holder.binding.ivFull
        imageView.onSingleTap = onSingleTap

        // ZoomableImageView resetta da sola lo zoom quando riceve una nuova
        // immagine (vedi override di setImageDrawable), quindi qui basta
        // il caricamento semplice, senza listener aggiuntivi.
        Glide.with(imageView)
            .load(photos[position])
            .into(imageView)
    }

    override fun getItemCount(): Int = photos.size
}
