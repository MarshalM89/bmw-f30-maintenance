package com.carnet.app.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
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

    /** Reads an entries file (or a full backup) for merging; null if unreadable. */
    fun readEntries(uri: Uri): List<Entry>? = runCatching {
        val text = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() } ?: return null
        parseEntries(text)
    }.getOrNull()

    fun mergeEntries(list: List<Entry>) = update { merge(it, list) }

    companion object {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; prettyPrint = true }

        fun decode(text: String): AppData {
            val d = json.decodeFromString(AppData.serializer(), text)
            return d.copy(
                items = Catalog.ensureItems(d.items),
                entries = d.entries.filterNot { it.id.startsWith(Seed.LEGACY_PREFIX) },
            )
        }

        /**
         * Accepts {"entries": [...]} (entries file or full backup) or a bare JSON array of entries.
         * Returns null when the text has no usable entries.
         */
        fun parseEntries(text: String): List<Entry>? = runCatching {
            val arr = when (val el = json.parseToJsonElement(text)) {
                is JsonArray -> el
                is JsonObject -> el["entries"] as? JsonArray
                else -> null
            } ?: return null
            arr.map { json.decodeFromJsonElement(Entry.serializer(), it) }
                .filterNot { it.id.startsWith(Seed.LEGACY_PREFIX) }
                .takeIf { it.isNotEmpty() }
        }.getOrNull()

        /** Adds entries; an entry with an existing id replaces it. Unknown schedule item ids are dropped. */
        fun merge(d: AppData, list: List<Entry>): AppData {
            val known = d.items.map { it.id }.toSet()
            val incoming = list.associateBy { it.id }.values.map { e -> e.copy(itemsDone = e.itemsDone.filter { it in known }.distinct()) }
            val ids = incoming.map { it.id }.toSet()
            return d.copy(entries = d.entries.filter { it.id !in ids } + incoming)
        }

        @Volatile private var instance: Repo? = null
        fun get(ctx: Context): Repo = instance ?: synchronized(this) {
            instance ?: Repo(ctx.applicationContext).also { instance = it }
        }
    }
}
