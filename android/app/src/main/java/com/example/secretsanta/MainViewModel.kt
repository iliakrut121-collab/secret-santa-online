package com.example.secretsanta

import android.app.Application
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val store = Store(application)
    private var api = Api(store.serverUrl)

    val serverUrl = mutableStateOf(store.serverUrl)
    val profile = mutableStateOf<Profile?>(store.loadProfile())
    val busy = mutableStateOf(false)
    val error = mutableStateOf<String?>(null)

    fun updateServerUrl(value: String) {
        val normalized = Api.normalize(value)
        store.serverUrl = normalized
        serverUrl.value = normalized
        api = Api(normalized)
        error.value = null
    }

    fun login(value: String) {
        viewModelScope.launch {
            busy.value = true
            error.value = null
            try {
                val response = api.login(value.trim())
                val user = profileFromJson(response.getJSONObject("user"))
                store.saveProfile(user)
                profile.value = user
            } catch (e: Exception) {
                error.value = e.message ?: "Не удалось войти"
            } finally {
                busy.value = false
            }
        }
    }

    fun register(newProfile: Profile) {
        viewModelScope.launch {
            busy.value = true
            error.value = null
            try {
                api.post("/api/users", newProfile.toJson())
                store.saveProfile(newProfile)
                profile.value = newProfile
            } catch (e: Exception) {
                error.value = e.message ?: "Не удалось зарегистрироваться"
            } finally {
                busy.value = false
            }
        }
    }

    fun logout() {
        store.clearProfile()
        profile.value = null
        error.value = null
    }
}
