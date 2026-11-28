package com.example.secretsanta

import org.json.JSONArray
import org.json.JSONObject

data class Profile(
    val id: String,
    val name: String,
    val contact: String,
    val colors: List<String>,
    val hobby: String,
    val activity: String,
    val character: String,
    val about: String
)

fun JSONArray.strings(): List<String> = (0 until length()).map { optString(it) }.filter { it.isNotBlank() }

fun Profile.toJson(): JSONObject = JSONObject()
    .put("id", id)
    .put("name", name)
    .put("contact", contact)
    .put("colors", JSONArray(colors))
    .put("hobby", hobby)
    .put("activity", activity)
    .put("character", character)
    .put("about", about)

fun profileFromJson(json: JSONObject): Profile = Profile(
    id = json.optString("id"),
    name = json.optString("name"),
    contact = json.optString("contact"),
    colors = json.optJSONArray("colors")?.strings() ?: emptyList(),
    hobby = json.optString("hobby"),
    activity = json.optString("activity"),
    character = json.optString("character"),
    about = json.optString("about")
)
