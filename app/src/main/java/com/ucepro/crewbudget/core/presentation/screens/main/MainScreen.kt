package com.ucepro.crewbudget.core.presentation.screens.main

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.lazy.items
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ucepro.crewbudget.core.domain.models.NotesEvent
import com.ucepro.crewbudget.core.presentation.ui.NoteItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: MainViewModel,
    onOpenArchive: () -> Unit     // ← кнопка переход в архив
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var text by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is NotesEvent.NavigateToArchive -> onOpenArchive()
                is NotesEvent.ShowError -> Toast.makeText(context, "Ошибка", Toast.LENGTH_SHORT)
                    .show()
            }
        }
    }
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.80f),
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                ),
                title = {
                    Text(
                        text = "Заметки",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                })
        }
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .padding(16.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TextField(
                value = text,
                onValueChange = { text = it }
            )

            Button(
                onClick = {
                    if (text.isNotBlank()) {
                        viewModel.addNote(text)
                        text = ""
                    }
                }

            ) {
                Text("Добавить")
            }

            LazyColumn {
                items(state.notes) { note ->
                    NoteItem(
                        modifier = Modifier,
                        note = note,
                        onCheckedChange = { isChecked ->
                            viewModel.updateNote(note.copy(isCompleted = isChecked))
                        },

                        )
                }

            }
        }

    }
}


