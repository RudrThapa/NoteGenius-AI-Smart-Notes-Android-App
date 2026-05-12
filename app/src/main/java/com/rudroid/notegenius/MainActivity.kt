package com.rudroid.notegenius

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.widget.NumberPicker
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.FilterChip
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.rudroid.notegenius.data.local.NoteEntity


class MainActivity : ComponentActivity() {

    private val mainViewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            NoteGeniusApp(viewModel = mainViewModel)
        }
    }
}

@Composable
fun NoteGeniusApp(viewModel: MainViewModel) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var showNotificationPermissionDialog by remember {
        mutableStateOf(false)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {}

    LaunchedEffect(Unit) {
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            showNotificationPermissionDialog = true
        }
    }

    if (showNotificationPermissionDialog) {
        AlertDialog(
            onDismissRequest = {
                showNotificationPermissionDialog = false
            },
            title = {
                Text("Enable reminders?")
            },
            text = {
                Text("NoteGenius uses notifications to alert you when a note reminder is due.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showNotificationPermissionDialog = false
                        notificationPermissionLauncher.launch(
                            Manifest.permission.POST_NOTIFICATIONS
                        )
                    }
                ) {
                    Text("Allow")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showNotificationPermissionDialog = false
                    }
                ) {
                    Text("Not now")
                }
            }
        )
    }



    LaunchedEffect(state.message) {
        state.message?.let { message ->
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = if (state.deletedNote != null) {
                    "Undo"
                } else {
                    null
                }
            )

            if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                viewModel.restoreDeletedNote()
            }

            viewModel.clearMessage()
        }
    }


    MaterialTheme(
        colorScheme = if (state.isDarkMode) darkColorScheme() else lightColorScheme()
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                NoteGeniusTopBar(
                    state = state,
                    viewModel = viewModel
                )
            },
            floatingActionButton = {
                if (state.screen == Screen.Home) {
                    FloatingActionButton(
                        onClick = { viewModel.edit(null) }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add note"
                        )
                    }
                }
            }
        ) { padding ->
            when (state.screen) {
                Screen.Home -> {
                    HomeScreen(
                        state = state,
                        viewModel = viewModel,
                        modifier = Modifier.padding(padding)
                    )
                }

                Screen.Detail -> {
                    NoteDetailScreen(
                        state = state,
                        viewModel = viewModel,
                        modifier = Modifier.padding(padding)
                    )
                }

                Screen.Editor -> {
                    EditorScreen(
                        state = state,
                        onSave = viewModel::saveNote,
                        onClearReminder = viewModel::clearReminder,
                        onBack = { viewModel.navigate(Screen.Home) },
                        modifier = Modifier.padding(padding)
                    )
                }

                Screen.Settings -> {
                    SettingsScreen(
                        state = state,
                        viewModel = viewModel,
                        modifier = Modifier.padding(padding)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NoteGeniusTopBar(
    state: UiState,
    viewModel: MainViewModel
) {
    CenterAlignedTopAppBar(
        title = {
            Text(
                text = when (state.screen) {
                    Screen.Home -> "My Notes"
                    Screen.Detail -> "Note"
                    Screen.Editor -> "Edit Note"
                    Screen.Settings -> "Settings"
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        navigationIcon = {
            if (state.screen != Screen.Home) {
                IconButton(
                    onClick = { viewModel.navigate(Screen.Home) }
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Back"
                    )
                }
            }
        },
        actions = {
            if (state.screen == Screen.Home) {
                IconButton(
                    onClick = { viewModel.navigate(Screen.Settings) }
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings"
                    )
                }
            }
        },
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    )
}

@Composable
private fun HomeScreen(
    state: UiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        OutlinedTextField(
            value = state.search,
            onValueChange = viewModel::updateSearch,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null
                )
            },
            label = { Text("Search notes") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${state.notes.size} notes",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val pinnedCount = state.notes.count { it.isPinned }

            if (pinnedCount > 0) {
                Text(
                    text = "$pinnedCount pinned",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            FilterChip(
                selected = state.filter == NoteFilter.All,
                onClick = {
                    viewModel.setFilter(NoteFilter.All)
                },
                label = {
                    Text("All")
                }
            )

            FilterChip(
                selected = state.filter == NoteFilter.Pinned,
                onClick = {
                    viewModel.setFilter(NoteFilter.Pinned)
                },
                label = {
                    Text("Pinned")
                }
            )

            FilterChip(
                selected = state.filter == NoteFilter.Reminders,
                onClick = {
                    viewModel.setFilter(NoteFilter.Reminders)
                },
                label = {
                    Text("Reminders")
                }
            )
        }


        Spacer(modifier = Modifier.height(12.dp))

        val filteredNotes = when (state.filter) {
            NoteFilter.All -> state.notes
            NoteFilter.Pinned -> state.notes.filter { it.isPinned }
            NoteFilter.Reminders -> state.notes.filter { it.reminderTime != null }
        }


        if (filteredNotes.isEmpty()) {
            val title = when {
                state.search.isNotBlank() -> "No matching notes"
                state.filter == NoteFilter.Pinned -> "No pinned notes"
                state.filter == NoteFilter.Reminders -> "No reminders"
                else -> "No notes yet"
            }

            val subtitle = when {
                state.search.isNotBlank() -> "Try a different search term."
                state.filter == NoteFilter.Pinned -> "Pinned notes will appear here."
                state.filter == NoteFilter.Reminders -> "Notes with reminders will appear here."
                else -> "Tap + to capture your first idea."
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(
                    items = filteredNotes,
                    key = { note -> note.noteId }
                ) { note ->
                    NoteCard(
                        note = note,
                        viewModel = viewModel
                    )
                }
            }
        }
    }
}

@Composable
private fun NoteCard(
    note: NoteEntity,
    viewModel: MainViewModel
) {
    val context = LocalContext.current
    var showDeleteDialog by remember {
        mutableStateOf(false)
    }


    Card(
        modifier = Modifier.fillMaxWidth().clickable {
            viewModel.openNote(note)
        },
        colors = CardDefaults.cardColors(
            containerColor = if (note.isPinned) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            }
        )

    ) {
        Column(
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = note.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    if (note.isPinned) {
                        Text(
                            text = "Pinned",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Text(
                        text = "Updated ${formatNoteTimestamp(note.timestamp)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )


                    Text(
                        text = note.content,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = { viewModel.togglePin(note) }
                ) {
                    Icon(
                        imageVector = Icons.Default.PushPin,
                        contentDescription = "Pin note",
                        tint = if (note.isPinned) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )

                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { viewModel.edit(note) }
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit"
                    )
                }

                IconButton(
                    onClick = { viewModel.generateSummary(note) }
                ) {
                    Icon(
                        imageVector = Icons.Default.Summarize,
                        contentDescription = "Summarize"
                    )
                }

                IconButton(
                    onClick = {
                        context.startActivity(viewModel.sharePdf(note))
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.PictureAsPdf,
                        contentDescription = "Export PDF"
                    )
                }

                IconButton(
                    onClick = {
                        showDeleteDialog = true
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete"
                    )
                }

            }

            if (note.reminderTime != null) {
                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = MaterialTheme.shapes.small
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formatReminderDate(note.reminderTime),
                            fontWeight = FontWeight.Medium
                        )

                        Text(
                            text = formatReminderClock(note.reminderTime),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = {
                showDeleteDialog = false
            },
            icon = {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = {
                Text("Delete note?")
            },
            text = {
                Text("This note will be permanently deleted from this device.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.delete(note)
                        showDeleteDialog = false
                    }
                ) {
                    Text(
                        text = "Delete",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

}

@Composable
private fun NoteDetailScreen(
    state: UiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val note = state.selectedNote
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scrollState = rememberScrollState()

    var showDeleteDialog by remember {
        mutableStateOf(false)
    }

    if (note == null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Note not found")

            TextButton(
                onClick = {
                    viewModel.navigate(Screen.Home)
                }
            ) {
                Text("Back")
            }
        }
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = note.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Updated ${formatNoteTimestamp(note.timestamp)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )


            if (note.reminderTime != null) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = MaterialTheme.shapes.small
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formatReminderDate(note.reminderTime),
                            fontWeight = FontWeight.Medium
                        )

                        Text(
                            text = formatReminderClock(note.reminderTime),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Text(
                text = note.content,
                style = MaterialTheme.typography.bodyLarge
            )

            if (note.summary.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "AI Summary",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )

                            TextButton(
                                onClick = {
                                    clipboard.setText(
                                        AnnotatedString(note.summary)
                                    )
                                }
                            ) {
                                Text("Copy")
                            }
                        }

                        Text(
                            text = note.summary,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedButton(
                onClick = {
                    viewModel.edit(note)
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Edit, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Edit")
            }

            OutlinedButton(
                onClick = {
                    viewModel.generateSummary(note)
                },
                enabled = !state.isBusy,
                modifier = Modifier.weight(1f)
            ) {
                if (state.isBusy) {
                    CircularProgressIndicator()
                } else {
                    Icon(Icons.Default.Summarize, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (note.summary.isBlank()) {
                            "Summarize"
                        } else {
                            "Regenerate"
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedButton(
                onClick = {
                    context.startActivity(viewModel.sharePdf(note))
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("PDF")
            }

            Button(
                onClick = {
                    showDeleteDialog = true
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Delete, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Delete")
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = {
                showDeleteDialog = false
            },
            icon = {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = {
                Text("Delete note?")
            },
            text = {
                Text("This note will be permanently deleted from this device.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.delete(note)
                        showDeleteDialog = false
                        viewModel.navigate(Screen.Home)
                    }
                ) {
                    Text(
                        text = "Delete",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}



@Composable
private fun EditorScreen(
    state: UiState,
    onSave: (String, String, Long?) -> Unit,
    onClearReminder: (NoteEntity?) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
){
    val context = LocalContext.current

    var title by remember(state.selectedNote) {
        mutableStateOf(state.selectedNote?.title.orEmpty())
    }

    var content by remember(state.selectedNote) {
        mutableStateOf(state.selectedNote?.content.orEmpty())
    }

    var reminderTime by remember(state.selectedNote) {
        mutableStateOf(state.selectedNote?.reminderTime)
    }

    var showReminderPicker by remember {
        mutableStateOf(false)
    }

    var showVoicePermissionDialog by remember {
        mutableStateOf(false)
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val words = result.data
            ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull()

        if (!words.isNullOrBlank()) {
            content = listOf(content, words)
                .filter { it.isNotBlank() }
                .joinToString("\n")
        }
    }

    val audioPermission = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceLauncher.launch(
                Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                    )
                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE,
                        Locale.getDefault()
                    )
                }
            )
        } else {
            Toast.makeText(
                context,
                "Microphone permission is required for voice notes.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Title") },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = content,
            onValueChange = { content = it },
            label = { Text("Content") },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            minLines = 10
        )

        OutlinedButton(
            onClick = { showReminderPicker = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Default.Notifications,
                contentDescription = null
            )

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = reminderTime?.let {
                    "Reminder: ${formatReminderTime(it)}"
                } ?: "Set reminder"
            )
        }

        if (reminderTime != null) {
            TextButton(
                onClick = {
                    reminderTime = null
                    onClearReminder(state.selectedNote)
                },
                modifier = Modifier.align(Alignment.End)
            ) {
                Text(
                    text = "Clear reminder",
                    color = MaterialTheme.colorScheme.error
                )
            }
        }


        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedButton(
                onClick = {
                    val hasMicPermission = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED

                    if (hasMicPermission) {
                        voiceLauncher.launch(
                            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(
                                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                                )
                                putExtra(
                                    RecognizerIntent.EXTRA_LANGUAGE,
                                    Locale.getDefault()
                                )
                            }
                        )
                    } else {
                        showVoicePermissionDialog = true
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = null
                )

                Spacer(modifier = Modifier.width(8.dp))

                Text("Voice")
            }

            Button(
                onClick = {
                    onSave(
                        title,
                        content,
                        reminderTime
                    )
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.Save,
                    contentDescription = null
                )

                Spacer(modifier = Modifier.width(8.dp))

                Text("Save")
            }
        }

        TextButton(
            onClick = onBack,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text("Cancel")
        }
    }

    if (showReminderPicker) {
        ReminderPickerDialog(
            initialTime = reminderTime,
            onDismiss = {
                showReminderPicker = false
            },
            onConfirm = { selectedTime ->
                reminderTime = selectedTime
                showReminderPicker = false
            }
        )
    }

    if (showVoicePermissionDialog) {
        AlertDialog(
            onDismissRequest = {
                showVoicePermissionDialog = false
            },
            title = {
                Text("Use voice notes?")
            },
            text = {
                Text("NoteGenius needs microphone access to turn your speech into note text.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showVoicePermissionDialog = false
                        audioPermission.launch(Manifest.permission.RECORD_AUDIO)
                    }
                ) {
                    Text("Allow")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showVoicePermissionDialog = false
                    }
                ) {
                    Text("Not now")
                }
            }
        )
    }
}

@Composable
private fun SettingsScreen(
    state: UiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "NoteGenius settings",
            style = MaterialTheme.typography.titleMedium
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Dark mode")

            Switch(
                checked = state.isDarkMode,
                onCheckedChange = viewModel::setDarkMode
            )
        }

        OutlinedTextField(
            value = state.apiKey,
            onValueChange = viewModel::setApiKey,
            label = { Text("Gemini API key") },
            supportingText = {
                Text("Leave empty to use the offline summary fallback.")
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ReminderPickerDialog(
    initialTime: Long?,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val calendar = remember {
        Calendar.getInstance().apply {
            timeInMillis = initialTime ?: System.currentTimeMillis()
        }
    }

    val currentYear = Calendar.getInstance().get(Calendar.YEAR)

    var day by remember {
        mutableStateOf(calendar.get(Calendar.DAY_OF_MONTH))
    }

    var month by remember {
        mutableStateOf(calendar.get(Calendar.MONTH))
    }

    var year by remember {
        mutableStateOf(calendar.get(Calendar.YEAR))
    }

    var hour by remember {
        mutableStateOf(
            calendar.get(Calendar.HOUR).let {
                if (it == 0) 12 else it
            }
        )
    }

    var minute by remember {
        mutableStateOf(calendar.get(Calendar.MINUTE))
    }

    var amPm by remember {
        mutableStateOf(calendar.get(Calendar.AM_PM))
    }

    val monthNames = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Set reminder")

                Text(
                    text = "$day ${monthNames[month]} $year",
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Picker(
                        value = day,
                        range = 1..31,
                        onValueChange = { day = it }
                    )

                    Picker(
                        value = month,
                        range = 0..11,
                        displayedValues = monthNames.toTypedArray(),
                        onValueChange = { month = it }
                    )

                    Picker(
                        value = year,
                        range = currentYear..currentYear + 5,
                        onValueChange = { year = it }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Picker(
                        value = hour,
                        range = 1..12,
                        onValueChange = { hour = it }
                    )

                    Picker(
                        value = minute,
                        range = 0..59,
                        formatter = { number ->
                            number.toString().padStart(2, '0')
                        },
                        onValueChange = { minute = it }
                    )

                    Picker(
                        value = amPm,
                        range = 0..1,
                        displayedValues = arrayOf("AM", "PM"),
                        onValueChange = { amPm = it }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val selected = Calendar.getInstance().apply {
                        set(Calendar.YEAR, year)
                        set(Calendar.MONTH, month)
                        set(Calendar.DAY_OF_MONTH, day)
                        set(Calendar.HOUR, if (hour == 12) 0 else hour)
                        set(Calendar.MINUTE, minute)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                        set(Calendar.AM_PM, amPm)
                    }

                    if (selected.timeInMillis > System.currentTimeMillis()) {
                        onConfirm(selected.timeInMillis)
                    }

                }
            ) {
                Text("Set")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss
            ) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun Picker(
    value: Int,
    range: IntRange,
    displayedValues: Array<String>? = null,
    formatter: (Int) -> String = { it.toString() },
    onValueChange: (Int) -> Unit
) {
    AndroidView(
        factory = { context ->
            NumberPicker(context).apply {
                minValue = range.first
                maxValue = range.last
                wrapSelectorWheel = true
                this.displayedValues = displayedValues
                setFormatter { number ->
                    formatter(number)
                }
                setOnValueChangedListener { _, _, newValue ->
                    onValueChange(newValue)
                }
                this.value = value
            }
        },
        update = { picker ->
            picker.value = value
        }
    )
}

private fun formatReminderTime(time: Long): String {
    return SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        .format(Date(time))
}

private fun formatReminderDate(time: Long): String {
    return SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        .format(Date(time))
}

private fun formatReminderClock(time: Long): String {
    return SimpleDateFormat("hh:mm a", Locale.getDefault())
        .format(Date(time))
}

private fun formatNoteTimestamp(time: Long): String {
    return SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        .format(Date(time))
}
