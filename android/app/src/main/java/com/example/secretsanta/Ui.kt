package com.example.secretsanta

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import java.util.UUID

@Composable
fun SantaApp(vm: MainViewModel = viewModel()) {
    val profile by vm.profile

    Box(Modifier.fillMaxSize()) {
        SnowBackground(Modifier.matchParentSize(), 60)
        AuthScreen(vm, profile)
    }
}

@Composable
private fun AuthScreen(vm: MainViewModel, profile: Profile?) {
    var mode by remember { mutableStateOf(0) }
    var loginValue by remember { mutableStateOf("") }

    val userId = remember(profile?.id) { profile?.id ?: UUID.randomUUID().toString() }
    var name by remember(profile?.id) { mutableStateOf(profile?.name ?: "") }
    var contact by remember(profile?.id) { mutableStateOf(profile?.contact ?: "") }
    var colorsText by remember(profile?.id) { mutableStateOf(profile?.colors?.joinToString(", ") ?: "") }
    var hobby by remember(profile?.id) { mutableStateOf(profile?.hobby ?: "") }
    var activity by remember(profile?.id) { mutableStateOf(profile?.activity ?: "") }
    var character by remember(profile?.id) { mutableStateOf(profile?.character ?: "") }
    var about by remember(profile?.id) { mutableStateOf(profile?.about ?: "") }
    var selectedColors by remember(profile?.id) { mutableStateOf(profile?.colors?.toSet() ?: emptySet()) }

    val busy by vm.busy
    val error by vm.error
    val presets = listOf("Красный", "Зелёный", "Золотой", "Синий", "Розовый", "Фиолетовый", "Белый", "Чёрный")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("🎄", style = MaterialTheme.typography.displayMedium)
        Text("Тайный Санта", style = MaterialTheme.typography.headlineLarge, color = SantaGold)
        Text(
            "Войдите по контакту или зарегистрируйтесь — всё на одном экране.",
            style = MaterialTheme.typography.bodyMedium,
            color = SantaCream.copy(alpha = 0.85f)
        )

        profile?.let { current ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = SantaGreen.copy(alpha = 0.9f))
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("✅ Вы вошли как ${current.name.ifBlank { "участник" }}", color = SantaGold, style = MaterialTheme.typography.titleMedium)
                    if (current.contact.isNotBlank()) {
                        Text("Контакт: ${current.contact}", color = SantaCream, style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedButton(onClick = { vm.logout() }) { Text("Выйти") }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ModeButton("Вход", selected = mode == 0, modifier = Modifier.weight(1f)) { mode = 0 }
            ModeButton("Регистрация", selected = mode == 1, modifier = Modifier.weight(1f)) { mode = 1 }
        }

        if (mode == 0) {
            OutlinedTextField(
                value = loginValue,
                onValueChange = { loginValue = it },
                label = { Text("Контакт, Telegram, телефон или ID") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { vm.login(loginValue) },
                enabled = loginValue.isNotBlank() && !busy,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = SantaGold, contentColor = SantaRedDark)
            ) {
                Text(if (busy) "Проверяем..." else "Войти")
            }
            Text(
                "Вход без пароля: введите тот же контакт, что указывали при регистрации.",
                style = MaterialTheme.typography.bodySmall,
                color = SantaCream.copy(alpha = 0.7f)
            )
        } else {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Имя *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = contact, onValueChange = { contact = it }, label = { Text("Контакт (Telegram, VK, телефон)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            Text("Цветовая гамма", style = MaterialTheme.typography.titleSmall, color = SantaGold)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                presets.forEach { preset ->
                    FilterChip(
                        selected = preset in selectedColors,
                        onClick = {
                            selectedColors = if (preset in selectedColors) selectedColors - preset else selectedColors + preset
                        },
                        label = { Text(preset) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SantaGold,
                            selectedLabelColor = SantaRedDark,
                            containerColor = SantaCard,
                            labelColor = SantaCream
                        )
                    )
                    Spacer(Modifier.width(6.dp))
                }
            }
            OutlinedTextField(value = colorsText, onValueChange = { colorsText = it }, label = { Text("Другие цвета через запятую") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = hobby, onValueChange = { hobby = it }, label = { Text("Хобби") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = activity, onValueChange = { activity = it }, label = { Text("Деятельность") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = character, onValueChange = { character = it }, label = { Text("Характер") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = about, onValueChange = { about = it }, label = { Text("О себе") }, minLines = 2, modifier = Modifier.fillMaxWidth())

            Button(
                onClick = {
                    val extra = colorsText.split(",").map { it.trim() }.filter { it.isNotBlank() }
                    vm.register(
                        Profile(
                            id = userId,
                            name = name.trim(),
                            contact = contact.trim(),
                            colors = (selectedColors + extra).distinct(),
                            hobby = hobby.trim(),
                            activity = activity.trim(),
                            character = character.trim(),
                            about = about.trim()
                        )
                    )
                },
                enabled = name.isNotBlank() && !busy,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = SantaGold, contentColor = SantaRedDark)
            ) {
                Text(if (busy) "Сохраняем..." else if (profile == null) "Зарегистрироваться" else "Обновить профиль")
            }
        }

        error?.let { Text(it, color = SantaError, style = MaterialTheme.typography.bodySmall) }
        ServerSettings(vm)
    }
}

@Composable
private fun ModeButton(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) SantaGold else SantaCard,
            contentColor = if (selected) SantaRedDark else SantaCream
        )
    ) {
        Text(text)
    }
}

@Composable
private fun ServerSettings(vm: MainViewModel) {
    var expanded by remember { mutableStateOf(false) }
    var url by remember { mutableStateOf(vm.serverUrl.value) }

    OutlinedButton(onClick = { expanded = !expanded }, modifier = Modifier.fillMaxWidth()) {
        Text("🌐 Сервер: ${vm.serverUrl.value}")
    }
    if (expanded) {
        OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("Адрес сервера") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Button(onClick = { vm.updateServerUrl(url); expanded = false }, modifier = Modifier.fillMaxWidth()) {
            Text("Применить")
        }
        Text(
            "Эмулятор: http://10.0.2.2:3000 · онлайн: https://secret-santa-online.onrender.com",
            style = MaterialTheme.typography.labelSmall,
            color = SantaCream.copy(alpha = 0.7f),
            textAlign = TextAlign.Start
        )
    }
}
