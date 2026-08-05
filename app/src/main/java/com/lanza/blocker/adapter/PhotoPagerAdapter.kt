package com.lanza.blocker.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.request.RequestListener
import com.bumptech.glide.request.target.Target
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

        Glide.with(imageView)
            .load(photos[position])
            .listener(object : RequestListener<android.graphics.drawable.Drawable> {
                override fun onLoadFailed(
                    e: GlideException?, model: Any?, target: Target<android.graphics.drawable.Drawable>?, isFirstResource: Boolean
                ): Boolean = false

                override fun onResourceReady(
                    resource: android.graphics.drawable.Drawable?, model: Any?,
                    target: Target<android.graphics.drawable.Drawable>?, dataSource: DataSource?, isFirstResource: Boolean
                ): Boolean {
                    imageView.post { imageView.resetZoom() }
                    return false
                }
            })
            .into(imageView)
    }

    override fun getItemCount(): Int = photos.size
}
