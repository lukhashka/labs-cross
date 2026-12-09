package ua.chnu.campustix.presentation.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ua.chnu.campustix.domain.saved.SavedPost
import ua.chnu.campustix.resources.Res
import ua.chnu.campustix.resources.ic_edit
import ua.chnu.campustix.resources.note_cancel
import ua.chnu.campustix.resources.note_dialog_title
import ua.chnu.campustix.resources.note_edit
import ua.chnu.campustix.resources.note_hint
import ua.chnu.campustix.resources.note_save
import ua.chnu.campustix.resources.post_card_stats
import ua.chnu.campustix.resources.saved_count
import ua.chnu.campustix.resources.saved_empty

private val SavedListMaxWidth = 720.dp

// Page 2 of the bottom navigation: what the SQL query returned.
// No loading or error states: the local database answers at once and works offline.
@Composable
fun SavedPostsList(
    savedPosts: List<SavedPost>,
    onAction: (HomeAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    // id of the post whose note is being edited; saveable, so the dialog survives rotation
    var editingPostId by rememberSaveable { mutableStateOf<Int?>(null) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        if (savedPosts.isEmpty()) {
            Text(
                text = stringResource(Res.string.saved_empty),
                modifier = Modifier.align(Alignment.Center).padding(32.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().widthIn(max = SavedListMaxWidth),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "count") {
                    Text(
                        text = stringResource(Res.string.saved_count, savedPosts.size),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(savedPosts, key = { it.post.id }) { saved ->
                    SavedPostCard(
                        saved = saved,
                        onToggleSave = { onAction(HomeAction.OnToggleSave(saved.post)) },
                        onEditNote = { editingPostId = saved.post.id },
                    )
                }
            }
        }
    }

    val editing = savedPosts.firstOrNull { it.post.id == editingPostId }
    if (editing != null) {
        NoteDialog(
            initialText = editing.note.orEmpty(),
            onDismiss = { editingPostId = null },
            onSave = { text ->
                onAction(HomeAction.OnSaveNote(editing.post.id, text))
                editingPostId = null
            },
        )
    }
}

@Composable
private fun SavedPostCard(saved: SavedPost, onToggleSave: () -> Unit, onEditNote: () -> Unit) {
    val post = saved.post
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = post.title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                // pressing the filled bookmark again deletes the row from the database
                SaveButton(isSaved = true, onClick = onToggleSave)
            }
            Text(
                text = post.body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            // 1:N - the tags come from the post_tags table
            if (post.tags.isNotEmpty()) {
                Text(
                    text = post.tags.joinToString(" ") { "#$it" },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            // 1:1 - the note comes from the post_notes table
            saved.note?.let { note ->
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodyMedium,
                        fontStyle = FontStyle.Italic,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(Res.string.post_card_stats, post.likes, post.views),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onEditNote) {
                    Icon(painterResource(Res.drawable.ic_edit), contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.note_edit))
                }
            }
        }
    }
}

@Composable
private fun NoteDialog(initialText: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf(initialText) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.note_dialog_title)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text(stringResource(Res.string.note_hint)) },
                minLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        // an empty note is saved as "no note": the row in post_notes is deleted
        confirmButton = {
            TextButton(onClick = { onSave(text) }) { Text(stringResource(Res.string.note_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.note_cancel)) }
        },
    )
}
