package com.fiifiitron

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import android.util.Log
import java.util.zip.CRC32

class SaveStorage(context: Context) {

    private val appContext = context.applicationContext

    private val preferences = appContext.getSharedPreferences(
        "fiifiitron_save_storage",
        Context.MODE_PRIVATE
    )

    fun getSelectedDirectory(): Uri? {
        val value = preferences.getString("save_directory_uri", null)
            ?: return null

        return try {
            Uri.parse(value)
        } catch (_: Exception) {
            null
        }
    }

    fun setSelectedDirectory(uri: Uri): Boolean {
        return try {
            val flags =
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION

            appContext.contentResolver.takePersistableUriPermission(
                uri,
                flags
            )

            preferences.edit()
                .putString("save_directory_uri", uri.toString())
                .apply()

            true
        } catch (error: Exception) {
            Log.e("FiiFiiTronSave", "Autorisation du dossier impossible", error)
            false
        }
    }

    fun hasSelectedDirectory(): Boolean {
        val uri = getSelectedDirectory() ?: return false

        return try {
            appContext.contentResolver.persistedUriPermissions.any {
                it.uri == uri &&
                    it.isReadPermission &&
                    it.isWritePermission
            }
        } catch (_: Exception) {
            false
        }
    }

    fun saveFileName(gameName: String, romData: ByteArray): String {
        val crc = CRC32().apply {
            update(romData)
        }.value.toString(16).padStart(8, '0')

        val safeName = gameName
            .substringBeforeLast(".", gameName)
            .replace(Regex("[^A-Za-z0-9_-]"), "_")
            .trim('_')
            .take(48)
            .ifBlank { "Game" }

        return "${safeName}_$crc.sav"
    }

    fun writeSave(
        gameName: String,
        romData: ByteArray,
        saveData: ByteArray
    ): Boolean {
        if (saveData.isEmpty() || !hasSelectedDirectory()) {
            return false
        }

        return try {
            val directory = getSelectedDirectory() ?: return false
            val fileName = saveFileName(gameName, romData)
            val fileUri = findOrCreateSaveFile(directory, fileName)
                ?: return false

            appContext.contentResolver
                .openOutputStream(fileUri, "wt")
                ?.use { output ->
                    output.write(saveData)
                    output.flush()
                } ?: return false

            // Vérification réelle de l'écriture sur le stockage.
            val verification = appContext.contentResolver
                .openInputStream(fileUri)
                ?.use { input -> input.readBytes() }
                ?: return false

            verification.contentEquals(saveData)
        } catch (error: Exception) {
            Log.e("FiiFiiTronSave", "Écriture de sauvegarde impossible", error)
            false
        }
    }

    fun readSave(
        gameName: String,
        romData: ByteArray
    ): ByteArray? {
        if (!hasSelectedDirectory()) {
            return null
        }

        return try {
            val directory = getSelectedDirectory() ?: return null
            val fileName = saveFileName(gameName, romData)
            val fileUri = findSaveFile(directory, fileName) ?: return null

            appContext.contentResolver
                .openInputStream(fileUri)
                ?.use { input -> input.readBytes() }
                ?.takeIf { it.isNotEmpty() }
        } catch (error: Exception) {
            Log.e("FiiFiiTronSave", "Lecture de sauvegarde impossible", error)
            null
        }
    }

    private fun findSaveFile(
        treeUri: Uri,
        fileName: String
    ): Uri? {
        val resolver = appContext.contentResolver
        val treeDocumentId = DocumentsContract.getTreeDocumentId(treeUri)

        val childrenUri =
            DocumentsContract.buildChildDocumentsUriUsingTree(
                treeUri,
                treeDocumentId
            )

        val projection = arrayOf(
            Document.COLUMN_DOCUMENT_ID,
            Document.COLUMN_DISPLAY_NAME
        )

        resolver.query(
            childrenUri,
            projection,
            null,
            null,
            null
        )?.use { cursor ->

            val idColumn = cursor.getColumnIndex(
                Document.COLUMN_DOCUMENT_ID
            )

            val nameColumn = cursor.getColumnIndex(
                Document.COLUMN_DISPLAY_NAME
            )

            if (idColumn < 0 || nameColumn < 0) {
                return null
            }

            while (cursor.moveToNext()) {
                val name = cursor.getString(nameColumn)

                if (name == fileName) {
                    val documentId = cursor.getString(idColumn)

                    return DocumentsContract.buildDocumentUriUsingTree(
                        treeUri,
                        documentId
                    )
                }
            }
        }

        return null
    }

    private fun findOrCreateSaveFile(
        treeUri: Uri,
        fileName: String
    ): Uri? {
        findSaveFile(treeUri, fileName)?.let {
            return it
        }

        return try {
            val treeDocumentId =
                DocumentsContract.getTreeDocumentId(treeUri)

            val parentUri =
                DocumentsContract.buildDocumentUriUsingTree(
                    treeUri,
                    treeDocumentId
                )

            DocumentsContract.createDocument(
                appContext.contentResolver,
                parentUri,
                "application/octet-stream",
                fileName
            )
        } catch (error: Exception) {
            Log.e("FiiFiiTronSave", "Création du fichier impossible", error)
            null
        }
    }
}
