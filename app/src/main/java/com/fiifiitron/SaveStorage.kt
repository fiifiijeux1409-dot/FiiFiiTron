package com.fiifiitron

import android.content.Context
import android.content.Intent
import android.net.Uri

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
        } catch (_: Exception) {
            false
        }
    }

    fun hasSelectedDirectory(): Boolean {
        val uri = getSelectedDirectory() ?: return false

        return try {
            appContext.contentResolver.persistedUriPermissions.any {
                it.uri == uri && it.isReadPermission && it.isWritePermission
            }
        } catch (_: Exception) {
            false
        }
    }
}
