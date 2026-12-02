package com.dilezber.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dilezber.app.DilEzberApp
import com.dilezber.app.data.Category
import com.dilezber.app.data.Phrase
import com.dilezber.app.notification.PracticeForegroundService
import com.dilezber.app.notification.ScheduleManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    app: DilEzberApp,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onSpeak: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val stateVersion by app.stateVersion.collectAsState()
    val repo = app.repository

    val allPhrases = remember(stateVersion) { repo.getAllPhrases() }
    val currentPhrase = remember(stateVersion) { repo.getCurrentPhrase() }
    val learnedIds = remember(stateVersion) { repo.getLearnedIds() }
    val favoriteIds = remember(stateVersion) { repo.getFavoriteIds() }
    var notifEnabled by remember(stateVersion) { mutableStateOf(repo.isNotificationEnabled()) }

    val toggleNotification: (Boolean) -> Unit = { enable ->
        if (enable && !hasNotificationPermission) {
            onRequestNotificationPermission()
        } else {
            repo.setNotificationEnabled(enable)
            notifEnabled = enable
            if (enable) {
                PracticeForegroundService.startOrUpdate(app)
                ScheduleManager.schedule(app, repo.getIntervalMinutes())
            } else {
                PracticeForegroundService.stop(app)
                ScheduleManager.cancel(app)
            }
            app.notifyDataChanged()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("DilEzber", fontWeight = FontWeight.Bold)
                        Text(
                            "Kilit Ekranı & Bildirim Pratiği",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Style, contentDescription = "Pratik") },
                    label = { Text("Pratik") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.List, contentDescription = "Kalıplar") },
                    label = { Text("Kalıplar") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.Settings, contentDescription = "Ayarlar") },
                    label = { Text("Ayarlar") }
                )
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (selectedTab) {
                0 -> PracticeTab(
                    app = app,
                    currentPhrase = currentPhrase,
                    totalCount = allPhrases.size,
                    learnedCount = learnedIds.size,
                    favoriteCount = favoriteIds.size,
                    isLearned = currentPhrase.id in learnedIds,
                    isFavorite = currentPhrase.id in favoriteIds,
                    notifEnabled = notifEnabled,
                    hasNotificationPermission = hasNotificationPermission,
                    onToggleNotification = toggleNotification,
                    onRequestPermission = onRequestNotificationPermission,
                    onSpeak = onSpeak
                )
                1 -> LibraryTab(
                    app = app,
                    phrases = allPhrases,
                    learnedIds = learnedIds,
                    favoriteIds = favoriteIds,
                    notifEnabled = notifEnabled,
                    onSpeak = onSpeak
                )
                2 -> SettingsTab(
                    app = app,
                    notifEnabled = notifEnabled,
                    onToggleNotification = toggleNotification
                )
            }
        }
    }
}

@Composable
private fun PracticeTab(
    app: DilEzberApp,
    currentPhrase: Phrase,
    totalCount: Int,
    learnedCount: Int,
    favoriteCount: Int,
    isLearned: Boolean,
    isFavorite: Boolean,
    notifEnabled: Boolean,
    hasNotificationPermission: Boolean,
    onToggleNotification: (Boolean) -> Unit,
    onRequestPermission: () -> Unit,
    onSpeak: (String) -> Unit
) {
    val repo = app.repository
    var showTurkish by remember(currentPhrase.id) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Notification Control Banner
        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (notifEnabled) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                }
            ),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (notifEnabled) "Bildirim Pratiği Açık" else "Bildirim Pratiği Kapalı",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (notifEnabled) {
                                "Kilit ekranında sadece İngilizcesi görünür; aşağı kaydırınca Türkçesi açılır."
                            } else {
                                "Açtığınızda bildirim çubuğunda sürekli pratik kartı sabit kalır."
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = notifEnabled,
                        onCheckedChange = { onToggleNotification(it) }
                    )
                }

                if (!hasNotificationPermission) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(onClick = onRequestPermission) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Bildirim İzni Ver")
                    }
                } else if (notifEnabled) {
                    Spacer(modifier = Modifier.height(8.dp))
                    FilledTonalButton(
                        onClick = {
                            repo.pickRandomPhrase(excludeId = currentPhrase.id)
                            app.notifyDataChanged()
                            PracticeForegroundService.startOrUpdate(app)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Bildirimdeki Kalıbı Şimdi Değiştir")
                    }
                }
            }
        }

        // Stats Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatChip(label = "Toplam", value = totalCount.toString(), modifier = Modifier.weight(1f))
            StatChip(label = "Öğrenilen", value = learnedCount.toString(), modifier = Modifier.weight(1f))
            StatChip(label = "Favori", value = favoriteCount.toString(), modifier = Modifier.weight(1f))
        }

        // Flashcard
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showTurkish = !showTurkish },
            shape = RoundedCornerShape(24.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AssistChip(
                        onClick = {},
                        label = { Text("${currentPhrase.category.emoji} ${currentPhrase.category.trLabel}") }
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AssistChip(
                            onClick = {},
                            label = { Text(currentPhrase.level) }
                        )
                        IconButton(onClick = { onSpeak(currentPhrase.english) }) {
                            Icon(Icons.Default.VolumeUp, contentDescription = "Seslendir")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = currentPhrase.english,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                if (currentPhrase.pronunciation.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = currentPhrase.pronunciation,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                AnimatedVisibility(visible = showTurkish) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        HorizontalDivider()
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = currentPhrase.turkish,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                        if (currentPhrase.exampleEn.isNotBlank()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "\"${currentPhrase.exampleEn}\"",
                                style = MaterialTheme.typography.bodyMedium,
                                fontStyle = FontStyle.Italic,
                                textAlign = TextAlign.Center
                            )
                            if (currentPhrase.exampleTr.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = currentPhrase.exampleTr,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                if (!showTurkish) {
                    Text(
                        text = "Türkçesini görmek için karta dokun 👇",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Card Action Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    repo.toggleFavorite(currentPhrase.id)
                    app.notifyDataChanged()
                    if (notifEnabled) PracticeForegroundService.startOrUpdate(app)
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Default.Star else Icons.Outlined.StarOutline,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (isFavorite) "Favoride" else "Favori")
            }

            OutlinedButton(
                onClick = {
                    repo.toggleLearned(currentPhrase.id)
                    app.notifyDataChanged()
                    if (notifEnabled) PracticeForegroundService.startOrUpdate(app)
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = if (isLearned) Icons.Default.CheckCircle else Icons.Default.Done,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (isLearned) "Öğrenildi" else "Öğrendim")
            }
        }

        Button(
            onClick = {
                repo.pickRandomPhrase(excludeId = currentPhrase.id)
                app.notifyDataChanged()
                if (notifEnabled) PracticeForegroundService.startOrUpdate(app)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Default.ArrowForward, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Sonraki Karışık Kart", fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun StatChip(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun LibraryTab(
    app: DilEzberApp,
    phrases: List<Phrase>,
    learnedIds: Set<String>,
    favoriteIds: Set<String>,
    notifEnabled: Boolean,
    onSpeak: (String) -> Unit
) {
    val repo = app.repository
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("ALL") }
    var showAddDialog by remember { mutableStateOf(false) }

    val filtered = remember(phrases, searchQuery, selectedFilter, learnedIds, favoriteIds) {
        phrases.filter { p ->
            val matchesFilter = when (selectedFilter) {
                "ALL" -> true
                "FAV" -> p.id in favoriteIds
                "LEARNED" -> p.id in learnedIds
                else -> p.category.name == selectedFilter
            }
            val q = searchQuery.trim()
            val matchesSearch = q.isEmpty() ||
                p.english.contains(q, ignoreCase = true) ||
                p.turkish.contains(q, ignoreCase = true)
            matchesFilter && matchesSearch
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Yeni Ekle")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("İngilizce veya Türkçe ara...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(14.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedFilter == "ALL",
                    onClick = { selectedFilter = "ALL" },
                    label = { Text("Tümü") }
                )
                FilterChip(
                    selected = selectedFilter == "FAV",
                    onClick = { selectedFilter = "FAV" },
                    label = { Text("⭐ Favoriler") }
                )
                FilterChip(
                    selected = selectedFilter == "LEARNED",
                    onClick = { selectedFilter = "LEARNED" },
                    label = { Text("✅ Öğrenilen") }
                )
                Category.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedFilter == cat.name,
                        onClick = { selectedFilter = cat.name },
                        label = { Text("${cat.emoji} ${cat.trLabel}") }
                    )
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { phrase ->
                    var expanded by remember { mutableStateOf(false) }
                    val isFav = phrase.id in favoriteIds
                    val isLearned = phrase.id in learnedIds

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expanded = !expanded },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = phrase.english,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${phrase.category.emoji} ${phrase.category.trLabel} • ${phrase.level}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row {
                                    IconButton(onClick = { onSpeak(phrase.english) }) {
                                        Icon(Icons.Default.VolumeUp, contentDescription = "Seslendir")
                                    }
                                    IconButton(onClick = {
                                        repo.toggleFavorite(phrase.id)
                                        app.notifyDataChanged()
                                    }) {
                                        Icon(
                                            if (isFav) Icons.Default.Star else Icons.Outlined.StarOutline,
                                            contentDescription = "Favori"
                                        )
                                    }
                                }
                            }

                            AnimatedVisibility(visible = expanded) {
                                Column(modifier = Modifier.padding(top = 8.dp)) {
                                    HorizontalDivider()
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = phrase.turkish,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Medium
                                    )
                                    if (phrase.exampleEn.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "\"${phrase.exampleEn}\"",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontStyle = FontStyle.Italic
                                        )
                                        if (phrase.exampleTr.isNotBlank()) {
                                            Text(
                                                text = phrase.exampleTr,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        AssistChip(
                                            onClick = {
                                                repo.toggleLearned(phrase.id)
                                                app.notifyDataChanged()
                                            },
                                            label = { Text(if (isLearned) "Öğrenildi ✓" else "Öğrendim İşaretle") }
                                        )
                                        AssistChip(
                                            onClick = {
                                                repo.setCurrentPhraseId(phrase.id)
                                                app.notifyDataChanged()
                                                if (notifEnabled) PracticeForegroundService.startOrUpdate(app)
                                            },
                                            label = { Text("Bildirime Gönder") }
                                        )
                                        if (phrase.isCustom) {
                                            AssistChip(
                                                onClick = {
                                                    repo.deleteCustomPhrase(phrase.id)
                                                    app.notifyDataChanged()
                                                },
                                                label = { Text("Sil") }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddPhraseDialog(
            onDismiss = { showAddDialog = false },
            onSave = { en, tr, exEn, exTr, cat ->
                repo.addCustomPhrase(en, tr, "", exEn, exTr, cat)
                app.notifyDataChanged()
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun AddPhraseDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, Category) -> Unit
) {
    var english by remember { mutableStateOf("") }
    var turkish by remember { mutableStateOf("") }
    var exampleEn by remember { mutableStateOf("") }
    var exampleTr by remember { mutableStateOf("") }
    var selectedCat by remember { mutableStateOf(Category.PHRASE) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Yeni Kalıp / Kelime Ekle") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = english,
                    onValueChange = { english = it },
                    label = { Text("İngilizce*") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = turkish,
                    onValueChange = { turkish = it },
                    label = { Text("Türkçe Anlamı*") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = exampleEn,
                    onValueChange = { exampleEn = it },
                    label = { Text("Örnek Cümle (İsteğe bağlı)") }
                )
                OutlinedTextField(
                    value = exampleTr,
                    onValueChange = { exampleTr = it },
                    label = { Text("Örnek Çevirisi (İsteğe bağlı)") }
                )
                Text("Kategori:", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Category.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCat == cat,
                            onClick = { selectedCat = cat },
                            label = { Text(cat.trLabel) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (english.isNotBlank() && turkish.isNotBlank()) {
                        onSave(english, turkish, exampleEn, exampleTr, selectedCat)
                    }
                }
            ) {
                Text("Kaydet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal")
            }
        }
    )
}

@Composable
private fun SettingsTab(
    app: DilEzberApp,
    notifEnabled: Boolean,
    onToggleNotification: (Boolean) -> Unit
) {
    val repo = app.repository
    var intervalMinutes by remember { mutableLongStateOf(repo.getIntervalMinutes()) }
    var startHour by remember { mutableIntStateOf(repo.getStartHour()) }
    var endHour by remember { mutableIntStateOf(repo.getEndHour()) }
    var hideLearned by remember { mutableStateOf(repo.isHideLearnedInNotif()) }
    var enabledCategories by remember { mutableStateOf(repo.getEnabledCategories()) }

    val intervalOptions = listOf(
        15L to "15 dk",
        30L to "30 dk",
        60L to "1 saat",
        120L to "2 saat",
        240L to "4 saat"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(shape = RoundedCornerShape(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Sürekli Bildirim", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Bildirim panelinde ve kilit ekranında sabit kalır.", style = MaterialTheme.typography.bodySmall)
                }
                Switch(checked = notifEnabled, onCheckedChange = onToggleNotification)
            }
        }

        Card(shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Değişim Sıklığı", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Gün içinde hangi aralıklarla yeni bir kalıp gösterilsin?",
                    style = MaterialTheme.typography.bodySmall
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    intervalOptions.forEach { (mins, label) ->
                        FilterChip(
                            selected = intervalMinutes == mins,
                            onClick = {
                                intervalMinutes = mins
                                repo.setIntervalMinutes(mins)
                                if (notifEnabled) {
                                    ScheduleManager.schedule(app, mins)
                                }
                            },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }

        Card(shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Aktif Saat Aralığı", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Bildirimdeki kelime sadece bu saatler arasında otomatik değişir.",
                    style = MaterialTheme.typography.bodySmall
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HourStepper(
                        label = "Başlangıç",
                        hour = startHour,
                        onHourChange = {
                            startHour = it
                            repo.setStartHour(it)
                        }
                    )
                    HourStepper(
                        label = "Bitiş",
                        hour = endHour,
                        onHourChange = {
                            endHour = it
                            repo.setEndHour(it)
                        }
                    )
                }
            }
        }

        Card(shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Bildirim Kategorileri", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Category.entries.forEach { cat ->
                        val isSelected = cat in enabledCategories
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                val next = if (isSelected && enabledCategories.size > 1) {
                                    enabledCategories - cat
                                } else {
                                    enabledCategories + cat
                                }
                                enabledCategories = next
                                repo.setEnabledCategories(next)
                            },
                            label = { Text("${cat.emoji} ${cat.trLabel}") }
                        )
                    }
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Öğrenilenleri Gizle", fontWeight = FontWeight.Medium)
                        Text(
                            "\"Öğrendim\" dediğiniz kalıplar otomatik değişimde çıkmaz.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Switch(
                        checked = hideLearned,
                        onCheckedChange = {
                            hideLearned = it
                            repo.setHideLearnedInNotif(it)
                        }
                    )
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "💡 Kilit Ekranı İpucu",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Telefonunuzun kilit ekranında bildirim içeriği gizleniyorsa:\n" +
                        "Telefon Ayarları → Bildirimler → Kilit Ekranı Bildirimleri bölümünden " +
                        "\"İçeriği göster\" seçeneğini aktif edin. Böylece kilidi açmadan İngilizce kalıbı görebilir, " +
                        "aşağı kaydırarak Türkçesini açabilirsiniz.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun HourStepper(label: String, hour: Int, onHourChange: (Int) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onHourChange((hour + 23) % 24) }) {
                Icon(Icons.Default.Remove, contentDescription = "Azalt")
            }
            Text(
                text = "%02d:00".format(hour),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = { onHourChange((hour + 1) % 24) }) {
                Icon(Icons.Default.Add, contentDescription = "Artır")
            }
        }
    }
}
