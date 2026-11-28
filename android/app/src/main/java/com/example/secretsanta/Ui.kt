package com.example.secretsanta

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import java.util.UUID

private val Mint = Color(0xFFB7F5C8)

@Composable
fun SantaApp(vm: MainViewModel = viewModel()) {
    val profile by vm.profile
    val magic by vm.magic

    Box(Modifier.fillMaxSize()) {
        SnowBackground(Modifier.matchParentSize())
        val current = profile
        if (current == null) {
            RegisterScreen(vm, null)
        } else {
            HomeScreen(vm, current)
        }
        magic?.let { match -> MagicOverlay(match, vm::dismissMagic) }
    }
}

@Composable
fun RegisterScreen(vm: MainViewModel, existing: Profile?) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var contact by remember { mutableStateOf(existing?.contact ?: "") }
    var colorsText by remember { mutableStateOf(existing?.colors?.joinToString(", ") ?: "") }
    var hobby by remember { mutableStateOf(existing?.hobby ?: "") }
    var activity by remember { mutableStateOf(existing?.activity ?: "") }
    var character by remember { mutableStateOf(existing?.character ?: "") }
    var about by remember { mutableStateOf(existing?.about ?: "") }
    var selectedColors by remember { mutableStateOf(existing?.colors?.toSet() ?: emptySet()) }

    val presets = listOf("Красный", "Зелёный", "Золотой", "Синий", "Розовый", "Фиолетовый", "Белый", "Чёрный")
    val saving by vm.busy
    val error by vm.error

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("🎄", style = MaterialTheme.typography.displayMedium)
        Text(
            "Тайный Санта",
            style = MaterialTheme.typography.headlineLarge,
            color = SantaGold
        )
        Text(
            "Расскажите о себе — другие участники увидят ваши предпочтения. Контакт пока скрыт.",
            style = MaterialTheme.typography.bodyMedium,
            color = SantaCream.copy(alpha = 0.85f)
        )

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
                vm.saveProfile(
                    Profile(
                        id = existing?.id ?: UUID.randomUUID().toString(),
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
            enabled = name.isNotBlank() && !saving,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = SantaGold, contentColor = SantaRedDark)
        ) {
            Text(if (saving) "Сохраняем..." else if (existing == null) "Зарегистрироваться" else "Сохранить изменения")
        }

        error?.let { Text(it, color = SantaError, style = MaterialTheme.typography.bodySmall) }
        ServerSettings(vm)
    }
}

@Composable
fun HomeScreen(vm: MainViewModel, me: Profile) {
    var tab by remember { mutableStateOf(0) }
    var showCreate by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    val snapshot by vm.snapshot
    val error by vm.error

    val tabs = listOf(
        "Лента" to Icons.Filled.CardGiftcard,
        "Мои" to Icons.Filled.Person,
        "Магия" to Icons.Filled.AutoAwesome,
        "Профиль" to Icons.Filled.Settings
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("🎄 Тайный Санта") },
                actions = {
                    IconButton(onClick = { vm.refresh() }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Обновить")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SantaRedDark,
                    titleContentColor = SantaGold,
                    actionIconContentColor = SantaGold
                )
            )
        },
        floatingActionButton = {
            if (tab <= 1 && !editing) {
                FloatingActionButton(
                    onClick = { showCreate = true },
                    containerColor = SantaGold,
                    contentColor = SantaRedDark
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Новое предложение")
                }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = SantaRedDark, contentColor = SantaCream) {
                tabs.forEachIndexed { index, item ->
                    NavigationBarItem(
                        selected = tab == index && !editing,
                        onClick = { tab = index; editing = false },
                        icon = { Icon(item.second, contentDescription = item.first) },
                        label = { Text(item.first) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = SantaGold,
                            selectedTextColor = SantaGold,
                            indicatorColor = SantaGreen,
                            unselectedIconColor = SantaCream.copy(alpha = 0.7f),
                            unselectedTextColor = SantaCream.copy(alpha = 0.7f)
                        )
                    )
                }
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize().background(SantaRedDark)) {
            if (editing) {
                RegisterScreen(vm, me)
            } else {
                when (tab) {
                    0 -> FeedTab(vm, me, snapshot)
                    1 -> MyTab(vm, me, snapshot)
                    2 -> MagicTab(snapshot)
                    else -> ProfileTab(vm, me, onEdit = { editing = true })
                }
            }
            error?.let { message ->
                Card(
                    modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SantaGreen)
                ) {
                    Text(message, color = SantaError, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                }
            }
        }
    }

    if (showCreate) {
        CreateOfferDialog(vm, onDismiss = { showCreate = false })
    }
}

@Composable
private fun FeedTab(vm: MainViewModel, me: Profile, snapshot: Snapshot?) {
    val offers = snapshot?.offers ?: emptyList()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { WelcomeCard(me, snapshot) }
        items(offers, key = { it.id }) { offer -> OfferCard(vm, me, offer) }
    }
}

@Composable
private fun MyTab(vm: MainViewModel, me: Profile, snapshot: Snapshot?) {
    val offers = snapshot?.offers ?: emptyList()
    val mine = offers.filter { it.authorId == me.id }
    val responded = offers.filter { offer -> offer.responses.any { it.userId == me.id } }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SectionTitle("Мои предложения") }
        if (mine.isEmpty()) item { EmptyCard("Вы ещё не публиковали предложения") }
        items(mine, key = { "mine-" + it.id }) { offer -> OfferCard(vm, me, offer) }
        item { SectionTitle("Мои отклики") }
        if (responded.isEmpty()) item { EmptyCard("Вы ещё не откликались") }
        items(responded, key = { "resp-" + it.id }) { offer -> OfferCard(vm, me, offer) }
    }
}

@Composable
private fun MagicTab(snapshot: Snapshot?) {
    val matches = snapshot?.matches ?: emptyList()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("✨ Магия", style = MaterialTheme.typography.headlineMedium, color = SantaGold)
            Text(
                " Здесь появятся контакты, когда откликов станет столько, сколько подарков.",
                style = MaterialTheme.typography.bodySmall,
                color = SantaCream.copy(alpha = 0.8f)
            )
        }
        if (matches.isEmpty()) item { EmptyCard("Совпадений пока нет. Откликнитесь на предложение или дождитесь участников!") }
        items(matches, key = { it.id }) { match -> MatchCard(match) }
    }
}

@Composable
private fun ProfileTab(vm: MainViewModel, me: Profile, onEdit: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(colors = CardDefaults.cardColors(containerColor = SantaCard), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("👤 ${me.name}", style = MaterialTheme.typography.titleLarge, color = SantaGold)
                if (me.contact.isNotBlank()) DetailRow("Контакт", me.contact)
                if (me.colors.isNotEmpty()) DetailRow("Цвета", me.colors.joinToString(", "))
                if (me.hobby.isNotBlank()) DetailRow("Хобби", me.hobby)
                if (me.activity.isNotBlank()) DetailRow("Деятельность", me.activity)
                if (me.character.isNotBlank()) DetailRow("Характер", me.character)
                if (me.about.isNotBlank()) DetailRow("О себе", me.about)
            }
        }
        Button(onClick = onEdit, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = SantaGold, contentColor = SantaRedDark)) {
            Text("Изменить профиль")
        }
        ServerSettings(vm)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { vm.refresh() }, modifier = Modifier.weight(1f)) { Text("Обновить") }
            OutlinedButton(onClick = { vm.logout() }, modifier = Modifier.weight(1f)) { Text("Выйти") }
        }
    }
}

@Composable
private fun WelcomeCard(me: Profile, snapshot: Snapshot?) {
    Card(colors = CardDefaults.cardColors(containerColor = SantaCard), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Привет, ${me.name}!", style = MaterialTheme.typography.titleLarge, color = SantaGold)
            Text(
                "Опубликуйте предложение или откликнитесь на другое. На одно предложение нужно столько откликов, сколько подарков в нём указано.",
                style = MaterialTheme.typography.bodyMedium
            )
            val count = snapshot?.offers?.size ?: 0
            Text("🎁 Объявлений в ленте: $count", style = MaterialTheme.typography.labelLarge, color = Mint)
        }
    }
}

@Composable
private fun OfferCard(vm: MainViewModel, me: Profile, offer: Offer) {
    val mine = offer.authorId == me.id
    val myResponse = offer.responses.firstOrNull { it.userId == me.id }
    val full = offer.responses.size >= offer.gifts

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SantaCard)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    "🎁 ${offer.author?.name?.ifBlank { "Участник" } ?: "Участник"}",
                    style = MaterialTheme.typography.titleMedium,
                    color = SantaGold,
                    modifier = Modifier.weight(1f)
                )
                Text("${offer.gifts} × ${offer.price} ₽", style = MaterialTheme.typography.labelLarge, color = Mint)
            }
            if (offer.note.isNotBlank()) {
                Text(offer.note, style = MaterialTheme.typography.bodyMedium)
            }
            offer.author?.let { PreferenceChips(it) }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (index in 0 until offer.gifts) {
                    val filled = index < offer.responses.size
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(
                                if (filled) SantaGold else SantaCream.copy(alpha = 0.12f),
                                RoundedCornerShape(50)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (filled) "✓" else "${index + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (filled) SantaRedDark else SantaCream.copy(alpha = 0.6f)
                        )
                    }
                }
            }
            Text(
                "Откликов: ${offer.responses.size} из ${offer.gifts}",
                style = MaterialTheme.typography.bodySmall,
                color = SantaCream.copy(alpha = 0.8f)
            )

            offer.responses.forEach { response -> ResponseRow(offer, me, response, vm) }

            when {
                offer.status == "magic" -> Text(
                    "✨ Магия! Контакты открыты во вкладке «Магия»",
                    style = MaterialTheme.typography.labelLarge,
                    color = SantaGold
                )
                mine -> Text(
                    "Это ваше предложение · можно отклонить отклик",
                    style = MaterialTheme.typography.bodySmall,
                    color = SantaCream.copy(alpha = 0.7f)
                )
                myResponse != null -> OutlinedButton(
                    onClick = { vm.cancelResponse(offer.id, me.id) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Отозвать отклик") }
                full -> Text("Все подарки уже заняты", style = MaterialTheme.typography.bodySmall, color = SantaError)
                else -> Button(
                    onClick = { vm.respond(offer.id) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = SantaGold, contentColor = SantaRedDark)
                ) { Text("Откликнуться 🎅") }
            }
        }
    }
}

@Composable
private fun ResponseRow(offer: Offer, me: Profile, response: SantaResponse, vm: MainViewModel) {
    val person = response.user
    val contact = person?.contact.orEmpty()
    val canRemove = offer.status == "open" && (offer.authorId == me.id || response.userId == me.id)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SantaGreen.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(Modifier.weight(1f)) {
            Text("🎅 ${person?.name?.ifBlank { "Участник" } ?: "Участник"}", style = MaterialTheme.typography.bodyMedium)
            if (contact.isNotBlank()) Text(contact, style = MaterialTheme.typography.bodySmall, color = SantaGold)
        }
        if (canRemove) {
            TextButton(onClick = { vm.cancelResponse(offer.id, response.userId) }) {
                Text(if (offer.authorId == me.id) "Отклонить" else "Отозвать", color = SantaError)
            }
        }
    }
}

@Composable
private fun MatchCard(match: MagicMatch) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SantaGreen.copy(alpha = 0.9f))
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("🎁 Связка от ${match.createdAt}", style = MaterialTheme.typography.labelSmall, color = Mint)
            match.participants.forEach { person ->
                Column {
                    Text("🎅 ${person.name.ifBlank { "Участник" }}", style = MaterialTheme.typography.titleSmall, color = SantaGold)
                    Text(person.contact.ifBlank { "Контакт не указан" }, style = MaterialTheme.typography.bodyMedium)
                    PreferenceChips(person)
                }
            }
        }
    }
}

@Composable
private fun PreferenceChips(person: Profile) {
    val details = listOfNotNull(
        person.colors.joinToString(", ").takeIf { it.isNotBlank() }?.let { "🎨 $it" },
        person.hobby.takeIf { it.isNotBlank() }?.let { "🧶 $it" },
        person.activity.takeIf { it.isNotBlank() }?.let { "💼 $it" },
        person.character.takeIf { it.isNotBlank() }?.let { "💛 $it" }
    )
    Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
        details.forEach { detail ->
            Box(
                Modifier
                    .background(SantaGreen.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(detail, style = MaterialTheme.typography.labelSmall, color = SantaCream)
            }
            Spacer(Modifier.width(6.dp))
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, color = SantaGold)
}

@Composable
private fun EmptyCard(text: String) {
    Card(colors = CardDefaults.cardColors(containerColor = SantaCard), shape = RoundedCornerShape(16.dp)) {
        Text(text, style = MaterialTheme.typography.bodySmall, color = SantaCream.copy(alpha = 0.8f), modifier = Modifier.padding(16.dp))
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Text("$label: $value", style = MaterialTheme.typography.bodyMedium)
}

@Composable
fun ServerSettings(vm: MainViewModel) {
    var expanded by remember { mutableStateOf(false) }
    var url by remember { mutableStateOf(vm.serverUrl.value) }

    OutlinedButton(onClick = { expanded = !expanded }, modifier = Modifier.fillMaxWidth()) {
        Text("🌐 Сервер: ${vm.serverUrl.value}")
    }
    if (expanded) {
        OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("Адрес сервера") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { vm.updateServerUrl(url); expanded = false }, modifier = Modifier.weight(1f)) {
                Text("Применить")
            }
            OutlinedButton(onClick = { vm.updateServerUrl(url); vm.refresh() }, modifier = Modifier.weight(1f)) {
                Text("Проверить")
            }
        }
        Text(
            "Эмулятор: http://10.0.2.2:3000 · телефон: http://IP-компьютера:3000 · онлайн: https://secret-santa-online.onrender.com",
            style = MaterialTheme.typography.labelSmall,
            color = SantaCream.copy(alpha = 0.7f),
            textAlign = TextAlign.Start
        )
    }
}

@Composable
fun CreateOfferDialog(vm: MainViewModel, onDismiss: () -> Unit) {
    var gifts by remember { mutableStateOf("3") }
    var price by remember { mutableStateOf("1000") }
    var note by remember { mutableStateOf("") }
    val giftsNumber = gifts.toIntOrNull()
    val priceNumber = price.toIntOrNull()
    val valid = giftsNumber != null && giftsNumber in 1..20 && priceNumber != null && priceNumber >= 0

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = SantaRed)) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Новое предложение 🎁", style = MaterialTheme.typography.titleLarge, color = SantaGold)
                OutlinedTextField(value = gifts, onValueChange = { gifts = it }, label = { Text("Количество подарков") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text("Цена за подарок, ₽") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Комментарий") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Text(
                    "Нужно ровно $giftsNumber отклик(ов), чтобы запустить магию.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Mint
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Отмена") }
                    Button(
                        onClick = { vm.createOffer(giftsNumber!!, priceNumber!!, note.trim(), onDismiss) },
                        enabled = valid && !vm.busy.value,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = SantaGold, contentColor = SantaRedDark)
                    ) { Text("Опубликовать") }
                }
            }
        }
    }
}
