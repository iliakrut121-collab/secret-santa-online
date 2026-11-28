package com.example.secretsanta

import android.content.Context
import org.json.JSONObject

class Store(context: Context) {

    private val prefs = context.getSharedPreferences("secret_santa", Context.MODE_PRIVATE)

    var serverUrl: String
        get() = prefs.getString("serverUrl", Api.DEFAULT_URL) ?: Api.DEFAULT_URL
        set(value) = prefs.edit().putString("serverUrl", value).apply()

    fun loadProfile(): Profile? {
        val raw = prefs.getString("profile", null) ?: return null
        return try {
            profileFromJson(JSONObject(raw))
        } catch (error: Exception) {
            null
        }
    }

    fun saveProfile(profile: Profile) {
        prefs.edit().putString("profile", profile.toJson().toString()).apply()
    }

    fun clearProfile() {
        prefs.edit().remove("profile").apply()
    }

    fun seenMatches(): Set<String> = prefs.getStringSet("seenMatches", emptySet()) ?: emptySet()

    fun markSeen(matchId: String) {
        val updated = seenMatches().toMutableSet()
        updated.add(matchId)
        prefs.edit().putStringSet("seenMatches", updated).apply()
    }
}
