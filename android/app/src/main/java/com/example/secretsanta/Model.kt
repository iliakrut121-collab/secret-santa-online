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

data class SantaResponse(
    val userId: String,
    val user: Profile?
)

data class Offer(
    val id: String,
    val authorId: String,
    val author: Profile?,
    val gifts: Int,
    val price: Int,
    val note: String,
    val status: String,
    val matchId: String?,
    val responses: List<SantaResponse>,
    val createdAt: Long
)

data class MagicMatch(
    val id: String,
    val offerId: String,
    val participantIds: List<String>,
    val participants: List<Profile>,
    val createdAt: Long
)

data class Snapshot(
    val version: Int,
    val users: List<Profile>,
    val offers: List<Offer>,
    val matches: List<MagicMatch>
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

private fun responseFromJson(json: JSONObject): SantaResponse {
    val user = json.optJSONObject("user")
    return SantaResponse(
        userId = json.optString("userId"),
        user = if (user == null || user.optString("id").isBlank()) null else profileFromJson(user)
    )
}

private fun offerFromJson(json: JSONObject): Offer {
    val author = json.optJSONObject("author")
    val responses = json.optJSONArray("responses")
    return Offer(
        id = json.optString("id"),
        authorId = json.optString("authorId"),
        author = if (author == null || author.optString("id").isBlank()) null else profileFromJson(author),
        gifts = json.optInt("gifts", 1),
        price = json.optInt("price", 0),
        note = json.optString("note"),
        status = json.optString("status", "open"),
        matchId = json.optString("matchId").ifBlank { null },
        responses = if (responses == null) emptyList() else (0 until responses.length()).map {
            responseFromJson(responses.getJSONObject(it))
        },
        createdAt = json.optLong("createdAt")
    )
}

private fun matchFromJson(json: JSONObject): MagicMatch {
    val ids = json.optJSONArray("participantIds")
    val participants = json.optJSONArray("participants")
    return MagicMatch(
        id = json.optString("id"),
        offerId = json.optString("offerId"),
        participantIds = ids?.strings() ?: emptyList(),
        participants = if (participants == null) emptyList() else (0 until participants.length()).map {
            profileFromJson(participants.getJSONObject(it))
        },
        createdAt = json.optLong("createdAt")
    )
}

fun snapshotFromJson(json: JSONObject): Snapshot {
    val users = json.optJSONArray("users")
    val offers = json.optJSONArray("offers")
    val matches = json.optJSONArray("matches")
    return Snapshot(
        version = json.optInt("version", 0),
        users = if (users == null) emptyList() else (0 until users.length()).map {
            profileFromJson(users.getJSONObject(it))
        },
        offers = if (offers == null) emptyList() else (0 until offers.length()).map {
            offerFromJson(offers.getJSONObject(it))
        },
        matches = if (matches == null) emptyList() else (0 until matches.length()).map {
            matchFromJson(matches.getJSONObject(it))
        }
    )
}
