package org.kashi.ghumoo.presentation.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.kashi.ghumoo.data.model.SavedLocationList
import org.kashi.ghumoo.data.model.TouristPlace
import org.kashi.ghumoo.data.model.mapsUrl
import org.kashi.ghumoo.presentation.component.CategoryIcon
import org.kashi.ghumoo.presentation.component.RenameListDialog
import org.kashi.ghumoo.presentation.component.StatusMessage
import org.kashi.ghumoo.presentation.component.formatDistance
import org.kashi.ghumoo.presentation.viewmodel.SavedPlacesViewModel

@Composable
fun SavedListsScreen(
    viewModel: SavedPlacesViewModel,
    onExploreMap: (SavedLocationList) -> Unit,
    onPlaceClick: (String) -> Unit,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val savedLists by viewModel.savedLists.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var listToDelete by remember { mutableStateOf<SavedLocationList?>(null) }
    var listToRename by remember { mutableStateOf<SavedLocationList?>(null) }
    var placeToDeleteFromList by remember { mutableStateOf<Pair<String, TouristPlace>?>(null) }

    // Refresh in case a trip was saved from the results screen.
    LaunchedEffect(Unit) { viewModel.loadSavedLists() }

    LaunchedEffect(message) {
        message?.let {
            onMessage(it)
            viewModel.clearMessage()
        }
    }

    val filteredLists = remember(savedLists, searchQuery) {
        if (searchQuery.isBlank()) savedLists
        else savedLists.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.searchLocationName.contains(searchQuery, ignoreCase = true)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (savedLists.size > 2) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Filter your trips") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear filter")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp),
                shape = RoundedCornerShape(16.dp)
            )
        }

        if (filteredLists.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                if (searchQuery.isNotBlank()) {
                    StatusMessage(
                        icon = Icons.Default.SearchOff,
                        title = "No matching trips",
                        message = "Nothing matches \"$searchQuery\". Try another word."
                    )
                } else {
                    StatusMessage(
                        icon = Icons.Default.BookmarkBorder,
                        title = "No saved trips yet",
                        message = "Search for a place, then tap the bookmark icon on the results to keep them here."
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredLists, key = { it.id }) { list ->
                    SavedListItemCard(
                        list = list,
                        onExploreMap = { onExploreMap(list) },
                        onRename = { listToRename = list },
                        onDeleteList = { listToDelete = list },
                        onRemovePlace = { place -> placeToDeleteFromList = list.id to place },
                        onPlaceClick = onPlaceClick
                    )
                }
            }
        }
    }

    listToDelete?.let { list ->
        AlertDialog(
            onDismissRequest = { listToDelete = null },
            icon = { Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Delete this trip?") },
            text = { Text("\"${list.title}\" and its ${list.places.size} places will be removed from this phone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteList(list.id)
                        listToDelete = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { listToDelete = null }) { Text("Cancel") }
            }
        )
    }

    placeToDeleteFromList?.let { (listId, place) ->
        AlertDialog(
            onDismissRequest = { placeToDeleteFromList = null },
            title = { Text("Remove place?") },
            text = { Text("Remove \"${place.name}\" from this trip?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.removePlaceFromList(listId, place.id)
                        placeToDeleteFromList = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { placeToDeleteFromList = null }) { Text("Cancel") }
            }
        )
    }

    listToRename?.let { list ->
        RenameListDialog(
            currentTitle = list.title,
            onDismiss = { listToRename = null },
            onRename = { newTitle ->
                viewModel.renameList(list.id, newTitle)
                listToRename = null
            }
        )
    }
}

@Composable
fun SavedListItemCard(
    list: SavedLocationList,
    onExploreMap: () -> Unit,
    onRename: () -> Unit,
    onDeleteList: () -> Unit,
    onRemovePlace: (TouristPlace) -> Unit,
    onPlaceClick: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 16.dp)) {
            // Title + overflow menu. Rename/Delete live in the menu so they never crowd the title.
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = 8.dp)
                ) {
                    Text(
                        text = list.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = listOf(
                            list.dateString,
                            if (list.places.size == 1) "1 place" else "${list.places.size} places"
                        ).filter { it.isNotBlank() }.joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "More options for ${list.title}")
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("Rename") },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                onRename()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = {
                                Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            },
                            onClick = {
                                menuOpen = false
                                onDeleteList()
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Two equal-width buttons with tight padding and single-line labels: safe on narrow screens.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val buttonPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                Button(
                    onClick = onExploreMap,
                    modifier = Modifier.weight(1f),
                    contentPadding = buttonPadding,
                    enabled = list.places.isNotEmpty()
                ) {
                    Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Open", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.weight(1f),
                    contentPadding = buttonPadding
                ) {
                    Text(if (expanded) "Hide places" else "Show places", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    if (list.places.isEmpty()) {
                        Text(
                            text = "No places left in this trip.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        list.places.forEach { place ->
                            SavedPlaceRow(
                                place = place,
                                onOpen = { onPlaceClick(place.mapsUrl()) },
                                onRemove = { onRemovePlace(place) }
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Tapping the row opens maps; the single trailing button removes it, so targets never touch. */
@Composable
private fun SavedPlaceRow(
    place: TouristPlace,
    onOpen: () -> Unit,
    onRemove: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .clickable(onClick = onOpen)
                .padding(start = 12.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryIcon(place.placeCategory, size = 36.dp)
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 4.dp)
            ) {
                Text(
                    text = place.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val distance = formatDistance(place.distanceFromMain)
                val subtitle = listOf(
                    if (place.isHiddenGem) "Hidden gem" else "",
                    distance,
                    place.description.ifEmpty { place.location.address }
                )
                    .filter { it.isNotBlank() }
                    .joinToString(" • ")
                if (subtitle.isNotEmpty()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Default.RemoveCircleOutline,
                    contentDescription = "Remove ${place.name}",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
