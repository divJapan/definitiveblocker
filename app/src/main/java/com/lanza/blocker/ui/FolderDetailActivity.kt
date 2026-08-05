package com.lanza.blocker.ui

import android.app.RecoverableSecurityException
import android.content.Intent
import android.content.IntentSender
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import com.lanza.blocker.R
import com.lanza.blocker.adapter.PhotoAdapter
import com.lanza.blocker.databinding.ActivityFolderDetailBinding
import com.lanza.blocker.storage.VaultRepository
import java.io.File

class FolderDetailActivity : BaseActivity() {

    private lateinit var binding: ActivityFolderDetailBinding
    private lateinit var adapter: PhotoAdapter
    private lateinit var photos: MutableList<File>
    private lateinit var folderId: String
    private var coverFileName: String? = null

    // Uri appena importati, in attesa dell'eventuale richiesta di eliminazione dalla galleria
    private var pendingGalleryUris: List<Uri> = emptyList()

    private val deleteRequestLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { /* risultato ignorato: se annullato, la foto resta comunque in galleria */ }

    private val pickImagesLauncher = registerForActivityResult(
        ActivityResultContracts.GetMultipleContents()
    ) { uris -> if (uris.isNotEmpty()) handleImport(uris) }

    private val photoViewerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { refresh() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFolderDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)

        folderId = intent.getStringExtra(FolderListActivity.EXTRA_FOLDER_ID) ?: return
        val folderName = intent.getStringExtra(FolderListActivity.EXTRA_FOLDER_NAME).orEmpty()
        supportActionBar?.title = folderName
        binding.toolbar.setNavigationOnClickListener { finish() }

        photos = VaultRepository.listPhotos(this, folderId).toMutableList()
        coverFileName = VaultRepository.loadFolders(this).find { it.id == folderId }?.coverFileName

        adapter = PhotoAdapter(
            photos = photos,
            coverFileName = { coverFileName },
            onClick = { position -> openViewer(position) }
        )

        binding.rvPhotos.layoutManager = GridLayoutManager(this, 3)
        binding.rvPhotos.adapter = adapter

        // Trascinamento (tenendo premuto) per riordinare le foto nella griglia.
        val touchHelper = ItemTouchHelper(object : ItemTouchHelper.SimpleCallback(
            ItemTouchHelper.UP or ItemTouchHelper.DOWN or ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT,
            0
        ) {
            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean {
                adapter.moveItem(viewHolder.bindingAdapterPosition, target.bindingAdapterPosition)
                return true
            }

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                // Non usato: lo swipe per eliminare non è abilitato, solo il trascinamento.
            }

            override fun clearView(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder) {
                super.clearView(recyclerView, viewHolder)
                // Il trascinamento è terminato: salva il nuovo ordine.
                VaultRepository.reorderPhotos(this@FolderDetailActivity, folderId, photos.map { it.name })
            }
        })
        touchHelper.attachToRecyclerView(binding.rvPhotos)

        binding.fabAdd.setOnClickListener { pickImagesLauncher.launch("image/*") }

        updateEmptyState()
    }

    private fun openViewer(position: Int) {
        val intent = Intent(this, PhotoViewerActivity::class.java).apply {
            putExtra(PhotoViewerActivity.EXTRA_FOLDER_ID, folderId)
            putExtra(PhotoViewerActivity.EXTRA_START_INDEX, position)
        }
        photoViewerLauncher.launch(intent)
    }

    private fun refresh() {
        photos.clear()
        photos.addAll(VaultRepository.listPhotos(this, folderId))
        coverFileName = VaultRepository.loadFolders(this).find { it.id == folderId }?.coverFileName
        adapter.notifyDataSetChanged()
        updateEmptyState()
    }

    private fun updateEmptyState() {
        binding.tvEmpty.visibility = if (photos.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE
    }

    private fun handleImport(uris: List<Uri>) {
        for (uri in uris) {
            VaultRepository.importPhoto(this, folderId, uri)
        }
        refresh()

        pendingGalleryUris = uris
        AlertDialog.Builder(this)
            .setTitle(R.string.delete_from_gallery_title)
            .setMessage(R.string.delete_from_gallery_message)
            .setPositiveButton(R.string.btn_delete) { _, _ -> deleteFromGallery(uris) }
            .setNegativeButton(R.string.btn_keep, null)
            .show()
    }

    /** Elimina le foto originali dalla galleria del telefono (MediaStore), gestendo i permessi per versione di Android. */
    private fun deleteFromGallery(uris: List<Uri>) {
        if (uris.isEmpty()) return

        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                val pendingIntent = MediaStore.createDeleteRequest(contentResolver, uris)
                val request = IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                deleteRequestLauncher.launch(request)
            }
            Build.VERSION.SDK_INT == Build.VERSION_CODES.Q -> {
                for (uri in uris) {
                    try {
                        contentResolver.delete(uri, null, null)
                    } catch (e: RecoverableSecurityException) {
                        val intentSender: IntentSender = e.userAction.actionIntent.intentSender
                        deleteRequestLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
                    } catch (e: Exception) {
                        // ignorato: la foto resta in galleria se non è stato possibile eliminarla
                    }
                }
            }
            else -> {
                for (uri in uris) {
                    try {
                        contentResolver.delete(uri, null, null)
                    } catch (e: Exception) {
                        // ignorato
                    }
                }
            }
        }
    }
}
