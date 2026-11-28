package com.example.secretsanta

import android.app.Application
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val store = Store(application)
    private var api = Api(store.serverUrl)

    val serverUrl = mutableStateOf(store.serverUrl)
    val profile = mutableStateOf<Profile?>(store.loadProfile())
    val snapshot = mutableStateOf<Snapshot?>(null)
    val magic = mutableStateOf<MagicMatch?>(null)
    val busy = mutableStateOf(false)
    val error = mutableStateOf<String?>(null)

    private var lastVersion = 0
    private val shownMatches = store.seenMatches().toMutableSet()
    private var pollJob: Job? = null

    init {
        if (profile.value != null) startPolling()
    }

    fun updateServerUrl(value: String) {
        val normalized = Api.normalize(value)
        store.serverUrl = normalized
        serverUrl.value = normalized
        api = Api(normalized)
        lastVersion = 0
        error.value = null
        refresh()
    }

    fun saveProfile(newProfile: Profile) {
        viewModelScope.launch {
            busy.value = true
            error.value = null
            try {
                api.post("/api/users", newProfile.toJson())
                store.saveProfile(newProfile)
                profile.value = newProfile
                lastVersion = 0
                startPolling()
                refresh()
            } catch (e: Exception) {
                error.value = e.message ?: "Не удалось сохранить профиль"
            } finally {
                busy.value = false
            }
        }
    }

    fun refresh() {
        val me = profile.value ?: return
        viewModelScope.launch {
            try {
                val json = api.get("/api/state?userId=${encode(me.id)}&version=$lastVersion")
                if (json.optBoolean("unchanged")) return@launch
                val state = snapshotFromJson(json)
                lastVersion = state.version
                snapshot.value = state
                error.value = null
                detectMagic(state, me.id)
            } catch (e: Exception) {
                error.value = e.message ?: "Нет связи с сервером"
            }
        }
    }

    fun createOffer(gifts: Int, price: Int, note: String, onDone: () -> Unit) {
        val me = profile.value ?: return
        viewModelScope.launch {
            busy.value = true
            error.value = null
            try {
                val body = JSONObject()
                    .put("authorId", me.id)
                    .put("gifts", gifts)
                    .put("price", price)
                    .put("note", note)
                api.post("/api/offers", body)
                lastVersion = 0
                refresh()
                onDone()
            } catch (e: Exception) {
                error.value = e.message ?: "Не удалось создать предложение"
            } finally {
                busy.value = false
            }
        }
    }

    fun respond(offerId: String) {
        val me = profile.value ?: return
        viewModelScope.launch {
            busy.value = true
            error.value = null
            try {
                api.post(
                    "/api/offers/$offerId/respond",
                    JSONObject().put("userId", me.id)
                )
                refresh()
            } catch (e: Exception) {
                error.value = e.message ?: "Не удалось откликнуться"
            } finally {
                busy.value = false
            }
        }
    }

    fun cancelResponse(offerId: String, userId: String) {
        viewModelScope.launch {
            busy.value = true
            error.value = null
            try {
                api.delete(
                    "/api/offers/$offerId/response/$userId",
                    JSONObject().put("actorId", profile.value?.id ?: "")
                )
                refresh()
            } catch (e: Exception) {
                error.value = e.message ?: "Не удалось отозвать отклик"
            } finally {
                busy.value = false
            }
        }
    }

    fun dismissMagic() {
        magic.value = null
    }

    fun logout() {
        pollJob?.cancel()
        store.clearProfile()
        profile.value = null
        snapshot.value = null
        magic.value = null
        lastVersion = 0
    }

    fun startPolling() {
        pollJob?.cancel()
        pollJob = viewModelScope.launch {
            while (isActive) {
                refresh()
                delay(3_000)
            }
        }
    }

    private fun detectMagic(state: Snapshot, meId: String) {
        val fresh = state.matches.firstOrNull { match ->
            meId in match.participantIds && match.id !in shownMatches
        } ?: return
        shownMatches.add(fresh.id)
        store.markSeen(fresh.id)
        magic.value = fresh
    }

    private fun encode(value: String): String =
        java.net.URLEncoder.encode(value, Charsets.UTF_8.name())

    override fun onCleared() {
        pollJob?.cancel()
        super.onCleared()
    }
}
