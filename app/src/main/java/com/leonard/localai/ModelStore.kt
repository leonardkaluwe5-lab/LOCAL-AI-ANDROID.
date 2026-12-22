
package com.leonard.localai

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File

class ModelStore(private val context: Context) {

    private val folder = File(context.filesDir, "models")

    init {
        folder.mkdirs()
    }

    fun importModel(uri: Uri): ModelInfo {
        val originalName = getFileName(uri)
        val safeName = originalName
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")

        require(safeName.lowercase().endsWith(".gguf")) {
            "Please select a GGUF model file."
        }

        val destination = File(folder, safeName)

        context.contentResolver.openInputStream(uri).use { input ->
            requireNotNull(input) { "Cannot open selected file." }

            destination.outputStream().use { output ->
                input.copyTo(output)
            }
        }

        require(destination.length() > 0) {
            "The imported model is empty."
        }

        return ModelInfo(destination.name, destination.absolutePath)
    }

    fun getModels(): List<ModelInfo> {
        return folder.listFiles()
            ?.filter {
                it.isFile && it.name.lowercase().endsWith(".gguf")
            }
            ?.map {
                ModelInfo(it.name, it.absolutePath)
            }
            ?: emptyList()
    }

    private fun getFileName(uri: Uri): String {
        var name = "model.gguf"

        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(
                    OpenableColumns.DISPLAY_NAME
                )

                if (index >= 0) {
                    name = cursor.getString(index) ?: name
                }
            }
        }

        return name
    }
}
