/*
 * OneCraft — Offline Reusable Saved Signatures Store
 * Copyright (C) 2025-2026 Tanmay Datta
 * Persists user-drawn vector signature strokes locally in app-private storage so signatures
 * can be reused across any PDF in Fill & Sign / Stirling PDF tools with one tap.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.docs

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class SavedSignatureRecord(
    val id: String,
    val name: String,
    val strokes: List<List<Pair<Float, Float>>>,
    val createdAtMs: Long = System.currentTimeMillis()
)

object SavedSignatureStore {

    private const val FILE_NAME = "onecraft_saved_signatures.json"

    fun loadAll(context: Context): List<SavedSignatureRecord> {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").ifBlank { "sig_$i" }
                    val name = obj.optString("name").ifBlank { "Signature ${i + 1}" }
                    val created = obj.optLong("createdAtMs", 0L)
                    val strokesArr = obj.optJSONArray("strokes") ?: continue
                    val strokes = mutableListOf<List<Pair<Float, Float>>>()
                    for (s in 0 until strokesArr.length()) {
                        val ptsArr = strokesArr.optJSONArray(s) ?: continue
                        val pts = mutableListOf<Pair<Float, Float>>()
                        for (p in 0 until ptsArr.length()) {
                            val pt = ptsArr.optJSONArray(p) ?: continue
                            if (pt.length() >= 2) {
                                pts += pt.optDouble(0, 0.0).toFloat() to pt.optDouble(1, 0.0).toFloat()
                            }
                        }
                        if (pts.size >= 2) strokes += pts
                    }
                    if (strokes.isNotEmpty()) {
                        add(SavedSignatureRecord(id = id, name = name, strokes = strokes, createdAtMs = created))
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveSignature(
        context: Context,
        name: String,
        strokes: List<List<Pair<Float, Float>>>
    ): List<SavedSignatureRecord> {
        if (strokes.isEmpty()) return loadAll(context)
        val existing = loadAll(context).toMutableList()
        val record = SavedSignatureRecord(
            id = "sig_${System.currentTimeMillis()}",
            name = name.trim().ifBlank { "Signature ${existing.size + 1}" },
            strokes = strokes
        )
        existing.add(0, record)
        val trimmed = existing.take(12)
        persist(context, trimmed)
        return trimmed
    }

    fun deleteSignature(context: Context, id: String): List<SavedSignatureRecord> {
        val updated = loadAll(context).filterNot { it.id == id }
        persist(context, updated)
        return updated
    }

    private fun persist(context: Context, items: List<SavedSignatureRecord>) {
        val arr = JSONArray()
        items.forEach { rec ->
            val obj = JSONObject()
            obj.put("id", rec.id)
            obj.put("name", rec.name)
            obj.put("createdAtMs", rec.createdAtMs)
            val strokesArr = JSONArray()
            rec.strokes.forEach { stroke ->
                val ptsArr = JSONArray()
                stroke.forEach { (x, y) ->
                    ptsArr.put(JSONArray().put(x.toDouble()).put(y.toDouble()))
                }
                strokesArr.put(ptsArr)
            }
            obj.put("strokes", strokesArr)
            arr.put(obj)
        }
        runCatching {
            File(context.filesDir, FILE_NAME).writeText(arr.toString(), Charsets.UTF_8)
        }
    }
}
