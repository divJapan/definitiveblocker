package com.lanza.blocker.model

data class FolderMeta(
    val id: String,
    var name: String,
    var coverFileName: String? = null,
    // Ordine personalizzato dei nomi file, impostato trascinando le foto
    // nell'album. Le foto non ancora presenti in questa lista (es. appena
    // importate) vengono mostrate in coda, ordinate per data.
    var photoOrder: MutableList<String> = mutableListOf()
)
