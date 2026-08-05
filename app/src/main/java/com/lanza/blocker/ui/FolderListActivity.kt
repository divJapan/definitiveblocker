package com.lanza.blocker.ui

import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.lanza.blocker.R
import com.lanza.blocker.adapter.FolderAdapter
import com.lanza.blocker.databinding.ActivityFolderListBinding
import com.lanza.blocker.model.FolderMeta
import com.lanza.blocker.storage.VaultRepository

class FolderListActivity : BaseActivity() {

    private lateinit var binding: ActivityFolderListBinding
    private lateinit var adapter: FolderAdapter
    private lateinit var folders: MutableList<FolderMeta>
    private lateinit var layoutManager: GridLayoutManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFolderListBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)

        folders = VaultRepository.loadFolders(this)

        adapter = FolderAdapter(
            context = this,
            items = folders,
            onClick = { folder ->
                val intent = Intent(this, FolderDetailActivity::class.java)
                intent.putExtra(EXTRA_FOLDER_ID, folder.id)
                intent.putExtra(EXTRA_FOLDER_NAME, folder.name)
                startActivity(intent)
            },
            onMenuClick = { folder -> showFolderOptions(folder) }
        )

        val savedColumns = getPrefs().getInt(KEY_GRID_COLUMNS, 2)
        layoutManager = GridLayoutManager(this, savedColumns)
        binding.rvFolders.layoutManager = layoutManager
        binding.rvFolders.adapter = adapter
        updateColumnsIcon(savedColumns)

        binding.btnToggleColumns.setOnClickListener {
            val newSpan = if (layoutManager.spanCount == 2) 3 else 2
            layoutManager.spanCount = newSpan
            getPrefs().edit().putInt(KEY_GRID_COLUMNS, newSpan).apply()
            updateColumnsIcon(newSpan)
        }

        binding.fabAdd.setOnClickListener { showCreateFolderDialog() }

        binding.etSearch.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                adapter.filter(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })

        updateEmptyState()
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        folders.clear()
        folders.addAll(VaultRepository.loadFolders(this))
        adapter.submitList(folders)
        // Riapplica un'eventuale ricerca in corso dopo il refresh
        adapter.filter(binding.etSearch.text?.toString().orEmpty())
        updateEmptyState()
    }

    private fun updateEmptyState() {
        binding.tvEmpty.visibility = if (folders.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE
    }

    private fun showCreateFolderDialog() {
        val input = EditText(this)
        input.hint = getString(R.string.folder_name_hint)

        AlertDialog.Builder(this)
            .setTitle(R.string.new_folder)
            .setView(input)
            .setPositiveButton(R.string.btn_create) { _, _ ->
                val name = input.text?.toString()?.trim().orEmpty()
                if (name.isNotEmpty()) {
                    VaultRepository.createFolder(this, name)
                    refresh()
                }
            }
            .setNegativeButton(R.string.btn_cancel, null)
            .show()
    }

    private fun showFolderOptions(folder: FolderMeta) {
        val options = arrayOf(
            getString(R.string.menu_rename_folder),
            getString(R.string.menu_change_cover),
            getString(R.string.menu_delete_folder)
        )
        AlertDialog.Builder(this)
            .setTitle(folder.name)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> showRenameDialog(folder)
                    1 -> showChangeCoverDialog(folder)
                    2 -> confirmDeleteFolder(folder)
                }
            }
            .show()
    }

    private fun showRenameDialog(folder: FolderMeta) {
        val input = EditText(this)
        input.setText(folder.name)
        AlertDialog.Builder(this)
            .setTitle(R.string.menu_rename_folder)
            .setView(input)
            .setPositiveButton(R.string.btn_save) { _, _ ->
                val name = input.text?.toString()?.trim().orEmpty()
                if (name.isNotEmpty()) {
                    VaultRepository.renameFolder(this, folder.id, name)
                    refresh()
                }
            }
            .setNegativeButton(R.string.btn_cancel, null)
            .show()
    }

    /** Mostra una griglia con le foto già presenti nella cartella, per sceglierne una come copertina. */
    private fun showChangeCoverDialog(folder: FolderMeta) {
        val photos = VaultRepository.listPhotos(this, folder.id)
        if (photos.isEmpty()) {
            Toast.makeText(this, R.string.no_photos_for_cover, Toast.LENGTH_SHORT).show()
            return
        }

        val recyclerView = RecyclerView(this)
        recyclerView.layoutManager = GridLayoutManager(this, 3)
        val dialog = AlertDialog.Builder(this)
            .setTitle(R.string.menu_change_cover)
            .setView(recyclerView)
            .setNegativeButton(R.string.btn_cancel, null)
            .create()

        recyclerView.adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): RecyclerView.ViewHolder {
                val imageView = ImageView(parent.context)
                val heightPx = (110 * resources.displayMetrics.density).toInt()
                imageView.layoutParams = RecyclerView.LayoutParams(
                    RecyclerView.LayoutParams.MATCH_PARENT,
                    heightPx
                )
                imageView.scaleType = ImageView.ScaleType.CENTER_CROP
                imageView.setPadding(4, 4, 4, 4)
                return object : RecyclerView.ViewHolder(imageView) {}
            }

            override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
                val file = photos[position]
                Glide.with(this@FolderListActivity).load(file).centerCrop().into(holder.itemView as ImageView)
                holder.itemView.setOnClickListener {
                    VaultRepository.setCover(this@FolderListActivity, folder.id, file.name)
                    refresh()
                    dialog.dismiss()
                }
            }

            override fun getItemCount(): Int = photos.size
        }

        dialog.show()
    }

    private fun confirmDeleteFolder(folder: FolderMeta) {
        AlertDialog.Builder(this)
            .setTitle(R.string.confirm_delete_folder_title)
            .setMessage(R.string.confirm_delete_folder_message)
            .setPositiveButton(R.string.btn_delete) { _, _ ->
                VaultRepository.deleteFolder(this, folder.id)
                refresh()
            }
            .setNegativeButton(R.string.btn_cancel, null)
            .show()
    }

    private fun getPrefs() = getSharedPreferences("lanza_blocker_settings", MODE_PRIVATE)

    private fun updateColumnsIcon(columns: Int) {
        // Icona diversa in base al numero di colonne attivo, per capire a colpo
        // d'occhio quale modalità è selezionata; il tocco cambia comunque sempre.
        binding.btnToggleColumns.contentDescription =
            getString(R.string.toggle_grid_columns) + " ($columns)"
    }

    companion object {
        const val EXTRA_FOLDER_ID = "extra_folder_id"
        const val EXTRA_FOLDER_NAME = "extra_folder_name"
        private const val KEY_GRID_COLUMNS = "grid_columns"
    }
}
