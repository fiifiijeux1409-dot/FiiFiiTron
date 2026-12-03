
package com.fiifiitron

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import org.json.JSONArray
import org.json.JSONObject

data class StoredCartridge(
    val name: String,
    val system: String,
    val fileName: String,
    val uri: String
) {
    fun toCartridgeGame(): CartridgeGame {
        return CartridgeGame(
            name = name,
            system = system,
            fileName = fileName
        )
    }
}

class CartridgeStorage(context: Context) {

    private val appContext = context.applicationContext

    private val preferences = appContext.getSharedPreferences(
        "fiifiitron_cartridges",
        Context.MODE_PRIVATE
    )

    fun getAll(): List<StoredCartridge> {
        val json = preferences.getString("games", "[]") ?: "[]"
        val result = mutableListOf<StoredCartridge>()

        try {
            val array = JSONArray(json)

            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue

                val name = item.optString("name")
                val system = item.optString("system")
                val fileName = item.optString("fileName")
                val uri = item.optString("uri")

                if (name.isNotBlank() && uri.isNotBlank()) {
                    result.add(
                        StoredCartridge(
                            name = name,
                            system = system,
                            fileName = fileName,
                            uri = uri
                        )
                    )
                }
            }
        } catch (_: Exception) {
            return emptyList()
        }

        return result
    }

    fun add(uri: Uri): StoredCartridge? {
        return try {
            val fileName = getFileName(uri) ?: return null

            val extension = fileName
                .substringAfterLast(".", "")
                .lowercase()

            if (extension != "gb" && extension != "gbc") {
                return null
            }

            val system = if (extension == "gbc") {
                "GAME BOY COLOR"
            } else {
                "GAME BOY"
            }

            val displayName = fileName
                .substringBeforeLast(".", fileName)
                .ifBlank { fileName }

            val cartridge = StoredCartridge(
                name = displayName,
                system = system,
                fileName = fileName,
                uri = uri.toString()
            )

            val games = getAll().toMutableList()

            if (games.none { it.uri == cartridge.uri }) {
                games.add(cartridge)
                save(games)
            }

            cartridge
        } catch (_: Exception) {
            null
        }
    }

    fun readRom(cartridge: StoredCartridge): ByteArray? {
        return try {
            appContext.contentResolver.openInputStream(
                Uri.parse(cartridge.uri)
            )?.use { input ->
                input.readBytes()
            }
        } catch (_: Exception) {
            null
        }
    }

    fun remove(cartridge: StoredCartridge) {
        val updated = getAll()
            .filterNot { it.uri == cartridge.uri }

        save(updated)
    }

    private fun getFileName(uri: Uri): String? {
        var result: String? = null

        appContext.contentResolver.query(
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
                    result = cursor.getString(index)
                }
            }
        }

        return result
    }

    private fun save(games: List<StoredCartridge>) {
        val array = JSONArray()

        games.forEach { game ->
            val item = JSONObject().apply {
                put("name", game.name)
                put("system", game.system)
                put("fileName", game.fileName)
                put("uri", game.uri)
            }

            array.put(item)
        }

        preferences.edit()
            .putString("games", array.toString())
            .apply()
    }
}
