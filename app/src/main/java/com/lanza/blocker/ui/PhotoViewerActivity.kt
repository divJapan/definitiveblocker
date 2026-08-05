package com.lanza.blocker.ui

import android.os.Bundle
import android.widget.Toast
import androidx.activity.addCallback
import androidx.appcompat.app.AlertDialog
import com.lanza.blocker.R
import com.lanza.blocker.adapter.PhotoPagerAdapter
import com.lanza.blocker.databinding.ActivityPhotoViewerBinding
import com.lanza.blocker.storage.VaultRepository
import java.io.File

/**
 * Visualizzatore a schermo intero, come nella galleria di sistema: si apre
 * con un singolo tocco su una foto, si può scorrere tra le foto della
 * cartella, ed offre le azioni di eliminazione o ripristino in galleria.
 */
class PhotoViewerActivity : BaseActivity() {

    private lateinit var binding: ActivityPhotoViewerBinding
    private lateinit var photos: MutableList<File>
    private lateinit var folderId: String
    private var changed = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPhotoViewerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        folderId = intent.getStringExtra(EXTRA_FOLDER_ID) ?: run { finish(); return }
        val startIndex = intent.getIntExtra(EXTRA_START_INDEX, 0)

        photos = VaultRepository.listPhotos(this, folderId).toMutableList()
        if (photos.isEmpty()) {
            finish()
            return
        }

        binding.pager.adapter = PhotoPagerAdapter(photos) { toggleControls() }
        binding.pager.setCurrentItem(startIndex.coerceIn(0, photos.size - 1), false)

        binding.toolbar.setNavigationOnClickListener { finishViewer() }

        binding.btnDelete.setOnClickListener { confirmDelete() }
        binding.btnRestoreGallery.setOnClickListener { confirmRestoreToGallery() }

        onBackPressedDispatcher.addCallback(this) { finishViewer() }
    }

    private fun currentPhoto(): File = photos[binding.pager.currentItem]

    private fun toggleControls() {
        val controlsVisible = binding.toolbar.visibility == android.view.View.VISIBLE
        val newVisibility = if (controlsVisible) android.view.View.GONE else android.view.View.VISIBLE
        binding.toolbar.visibility = newVisibility
        binding.bottomBar.visibility = newVisibility
    }

    private fun confirmDelete() {
        AlertDialog.Builder(this)
            .setTitle(R.string.confirm_delete_photo_title)
            .setMessage(R.string.confirm_delete_photo_message)
            .setPositiveButton(R.string.btn_delete) { _, _ -> deleteCurrentAndAdvance() }
            .setNegativeButton(R.string.btn_cancel, null)
            .show()
    }

    private fun confirmRestoreToGallery() {
        AlertDialog.Builder(this)
            .setTitle(R.string.restore_to_gallery)
            .setMessage(R.string.restore_to_gallery_message)
            .setPositiveButton(R.string.btn_restore) { _, _ -> restoreCurrent(removeFromVault = false) }
            .setNeutralButton(R.string.btn_restore_and_remove) { _, _ -> restoreCurrent(removeFromVault = true) }
            .setNegativeButton(R.string.btn_cancel, null)
            .show()
    }

    private fun restoreCurrent(removeFromVault: Boolean) {
        val photo = currentPhoto()
        val success = VaultRepository.restoreToGallery(this, folderId, photo.name)
        if (!success) {
            Toast.makeText(this, R.string.restore_failed, Toast.LENGTH_SHORT).show()
            return
        }
        Toast.makeText(this, R.string.restore_success, Toast.LENGTH_SHORT).show()
        changed = true
        if (removeFromVault) {
            VaultRepository.deletePhoto(this, folderId, photo.name)
            removeCurrentFromViewer()
        }
    }

    private fun deleteCurrentAndAdvance() {
        val photo = currentPhoto()
        VaultRepository.deletePhoto(this, folderId, photo.name)
        changed = true
        removeCurrentFromViewer()
    }

    private fun removeCurrentFromViewer() {
        val index = binding.pager.currentItem
        photos.removeAt(index)
        if (photos.isEmpty()) {
            finishViewer()
            return
        }
        binding.pager.adapter?.notifyItemRemoved(index)
    }

    private fun finishViewer() {
        setResult(if (changed) RESULT_OK else RESULT_CANCELED)
        finish()
    }

    companion object {
        const val EXTRA_FOLDER_ID = "extra_folder_id"
        const val EXTRA_START_INDEX = "extra_start_index"
    }
}
