package com.carnet.app.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.Json
import java.io.File

class Repo private constructor(private val ctx: Context) {
    private val file = File(ctx.filesDir, "carnet.json")
    private val _data = MutableStateFlow(load())
    val data: StateFlow<AppData> = _data

    private fun load(): AppData {
        if (!file.exists()) return Seed.initial()
        return runCatching { decode(file.readText()) }.getOrElse { Seed.initial() }
    }

    @Synchronized
    fun update(f: (AppData) -> AppData) {
        val next = f(_data.value)
        _data.value = next
        val tmp = File(ctx.filesDir, "carnet.json.tmp")
        tmp.writeText(json.encodeToString(AppData.serializer(), next))
        tmp.renameTo(file)
    }

    fun exportTo(uri: Uri) {
        ctx.contentResolver.openOutputStream(uri, "wt")?.use {
            it.write(json.encodeToString(AppData.serializer(), _data.value).toByteArray())
        } ?: error("Cannot open file")
    }

    /** Reads a backup; returns null if the file is not a valid Carnet backup. */
    fun readBackup(uri: Uri): AppData? = runCatching {
        val text = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() } ?: return null
        decode(text)
    }.getOrNull()

    fun replaceWith(d: AppData) = update { d }

    companion object {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; prettyPrint = true }

        fun decode(text: String): AppData {
            val d = json.decodeFromString(AppData.serializer(), text)
            return d.copy(
                items = Catalog.ensureItems(d.items),
                entries = d.entries.filterNot { it.id.startsWith(Seed.LEGACY_PREFIX) },
            )
        }

        @Volatile private var instance: Repo? = null
        fun get(ctx: Context): Repo = instance ?: synchronized(this) {
            instance ?: Repo(ctx.applicationContext).also { instance = it }
        }
    }
}
