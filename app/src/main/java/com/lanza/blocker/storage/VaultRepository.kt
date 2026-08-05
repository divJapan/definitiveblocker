package com.lanza.blocker.storage

import android.content.Context
import android.net.Uri
import android.os.Build
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.lanza.blocker.model.FolderMeta
import java.io.File
import java.util.UUID

/**
 * Gestisce la persistenza locale (nella memoria privata dell'app, non accessibile
 * da altre app) delle cartelle e delle foto di Lanza Blocker.
 */
object VaultRepository {

    private const val FOLDERS_INDEX = "folders.json"
    private val gson = Gson()

    private fun vaultDir(context: Context): File {
        val dir = File(context.filesDir, "vault")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun indexFile(context: Context): File = File(vaultDir(context), FOLDERS_INDEX)

    fun loadFolders(context: Context): MutableList<FolderMeta> {
        val file = indexFile(context)
        if (!file.exists()) return mutableListOf()
        return try {
            val type = object : TypeToken<MutableList<FolderMeta>>() {}.type
            gson.fromJson(file.readText(), type) ?: mutableListOf()
        } catch (e: Exception) {
            mutableListOf()
        }
    }

    private fun saveFolders(context: Context, folders: List<FolderMeta>) {
        indexFile(context).writeText(gson.toJson(folders))
    }

    fun getFolderDir(context: Context, folderId: String): File {
        val dir = File(vaultDir(context), folderId)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun createFolder(context: Context, name: String): FolderMeta {
        val folders = loadFolders(context)
        val meta = FolderMeta(id = UUID.randomUUID().toString(), name = name)
        getFolderDir(context, meta.id)
        folders.add(meta)
        saveFolders(context, folders)
        return meta
    }

    fun renameFolder(context: Context, folderId: String, newName: String) {
        val folders = loadFolders(context)
        folders.find { it.id == folderId }?.name = newName
        saveFolders(context, folders)
    }

    fun deleteFolder(context: Context, folderId: String) {
        val folders = loadFolders(context)
        folders.removeAll { it.id == folderId }
        saveFolders(context, folders)
        getFolderDir(context, folderId).deleteRecursively()
    }

    fun listPhotos(context: Context, folderId: String): List<File> {
        val dir = getFolderDir(context, folderId)
        val allFiles = dir.listFiles { f -> f.isFile && f.name != FOLDERS_INDEX }
            ?.toList() ?: emptyList()

        val meta = loadFolders(context).find { it.id == folderId }
        val order = meta?.photoOrder ?: mutableListOf()

        // Le foto già presenti nell'ordine personalizzato vengono mostrate
        // in quella sequenza; le eventuali nuove (non ancora in `order`)
        // vengono aggiunte in coda, ordinate per data più recente.
        val orderedKnown = order.mapNotNull { name -> allFiles.find { it.name == name } }
        val unknown = allFiles.filter { f -> !order.contains(f.name) }
            .sortedByDescending { it.lastModified() }

        return orderedKnown + unknown
    }

    /** Salva il nuovo ordine delle foto scelto dall'utente trascinandole. */
    fun reorderPhotos(context: Context, folderId: String, orderedFileNames: List<String>) {
        val folders = loadFolders(context)
        val meta = folders.find { it.id == folderId } ?: return
        meta.photoOrder = orderedFileNames.toMutableList()
        saveFolders(context, folders)
    }

    /** Copia il contenuto di un content:// Uri della galleria dentro la cartella privata dell'app. */
    fun importPhoto(context: Context, folderId: String, uri: Uri): File? {
        return try {
            val dir = getFolderDir(context, folderId)
            val fileName = "img_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg"
            val destFile = File(dir, fileName)
            context.contentResolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            // Se non esiste ancora una copertina per questa cartella, imposta questa come copertina
            val folders = loadFolders(context)
            val meta = folders.find { it.id == folderId }
            if (meta != null) {
                if (meta.coverFileName == null) {
                    meta.coverFileName = fileName
                }
                meta.photoOrder.add(fileName)
                saveFolders(context, folders)
            }
            destFile
        } catch (e: Exception) {
            null
        }
    }

    fun setCover(context: Context, folderId: String, fileName: String) {
        val folders = loadFolders(context)
        folders.find { it.id == folderId }?.coverFileName = fileName
        saveFolders(context, folders)
    }

    fun deletePhoto(context: Context, folderId: String, fileName: String) {
        val dir = getFolderDir(context, folderId)
        File(dir, fileName).delete()
        val folders = loadFolders(context)
        val meta = folders.find { it.id == folderId }
        if (meta != null) {
            meta.photoOrder.remove(fileName)
            if (meta.coverFileName == fileName) {
                val remaining = listPhotos(context, folderId)
                meta.coverFileName = remaining.firstOrNull()?.name
            }
            saveFolders(context, folders)
        }
    }

    /**
     * Copia la foto dalla cassaforte privata alla galleria pubblica del telefono
     * (MediaStore), rendendola di nuovo visibile nell'app Foto/Galleria di sistema.
     * Ritorna true se l'operazione è andata a buon fine.
     */
    fun restoreToGallery(context: Context, folderId: String, fileName: String): Boolean {
        val sourceFile = File(getFolderDir(context, folderId), fileName)
        if (!sourceFile.exists()) return false

        return try {
            val values = android.content.ContentValues().apply {
                put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, "Pictures/LanzaBlocker")
                    put(android.provider.MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                android.provider.MediaStore.Images.Media.getContentUri(android.provider.MediaStore.VOLUME_EXTERNAL_PRIMARY)
            } else {
                android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            }
            val uri = context.contentResolver.insert(collection, values) ?: return false

            context.contentResolver.openOutputStream(uri)?.use { out ->
                sourceFile.inputStream().use { input -> input.copyTo(out) }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(android.provider.MediaStore.Images.Media.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
            }
            true
        } catch (e: Exception) {
            false
        }
    }

    fun getCoverFile(context: Context, meta: FolderMeta): File? {
        val name = meta.coverFileName ?: return null
        val f = File(getFolderDir(context, meta.id), name)
        return if (f.exists()) f else null
    }
}
