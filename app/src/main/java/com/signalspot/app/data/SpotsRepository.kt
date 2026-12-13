package com.signalspot.app.data

import android.content.Context
import com.signalspot.app.model.SavedSpot
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class SpotsRepository(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    fun loadSpots(): List<SavedSpot> {
        val raw = prefs.getString(KEY_SAVED_SPOTS, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            val spots = mutableListOf<SavedSpot>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val speed = if (obj.has("speedMbps") && !obj.isNull("speedMbps")) {
                    obj.getDouble("speedMbps")
                } else {
                    null
                }
                spots.add(
                    SavedSpot(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        placeName = obj.optString("placeName", "Unnamed Spot"),
                        ssid = obj.optString("ssid", "Unknown Wi-Fi"),
                        signalDbm = obj.optInt("signalDbm", -100),
                        qualityScore = obj.optInt("qualityScore", 0),
                        speedMbps = speed,
                        timestampMillis = obj.optLong("timestampMillis", System.currentTimeMillis())
                    )
                )
            }
            rankBestFirst(spots)
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveSpot(
        placeName: String,
        ssid: String,
        signalDbm: Int,
        qualityScore: Int,
        speedMbps: Double?
    ): List<SavedSpot> {
        val updated = loadSpots().toMutableList()
        updated.add(
            SavedSpot(
                id = UUID.randomUUID().toString(),
                placeName = placeName.trim().ifBlank { "Saved Spot" },
                ssid = ssid,
                signalDbm = signalDbm,
                qualityScore = qualityScore,
                speedMbps = speedMbps,
                timestampMillis = System.currentTimeMillis()
            )
        )
        val ranked = rankBestFirst(updated)
        persist(ranked)
        return ranked
    }

    fun deleteSpot(id: String): List<SavedSpot> {
        val ranked = rankBestFirst(loadSpots().filterNot { it.id == id })
        persist(ranked)
        return ranked
    }

    fun clearSpots(): List<SavedSpot> {
        prefs.edit().remove(KEY_SAVED_SPOTS).apply()
        return emptyList()
    }

    private fun rankBestFirst(spots: List<SavedSpot>): List<SavedSpot> {
        return spots.sortedWith(
            compareByDescending<SavedSpot> { spot ->
                (spot.speedMbps ?: 0.0) * 1.5 + spot.qualityScore
            }
                .thenByDescending { it.signalDbm }
                .thenByDescending { it.timestampMillis }
        )
    }

    private fun persist(spots: List<SavedSpot>) {
        val array = JSONArray()
        spots.forEach { spot ->
            val obj = JSONObject().apply {
                put("id", spot.id)
                put("placeName", spot.placeName)
                put("ssid", spot.ssid)
                put("signalDbm", spot.signalDbm)
                put("qualityScore", spot.qualityScore)
                if (spot.speedMbps != null) {
                    put("speedMbps", spot.speedMbps)
                } else {
                    put("speedMbps", JSONObject.NULL)
                }
                put("timestampMillis", spot.timestampMillis)
            }
            array.put(obj)
        }
        prefs.edit().putString(KEY_SAVED_SPOTS, array.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "signalspot_prefs"
        private const val KEY_SAVED_SPOTS = "saved_spots"
    }
}
