package org.kashi.ghumoo.presentation.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.kashi.ghumoo.data.model.Location
import org.kashi.ghumoo.data.model.PlaceCategory
import org.kashi.ghumoo.data.model.TouristPlace
import kotlin.math.roundToInt

/** "850 m", "3.4 km", "120 km" – formatted without platform-specific String.format. */
fun formatDistance(km: Double): String = when {
    km <= 0.0 -> ""
    km < 1.0 -> "${(km * 1000).roundToInt()} m"
    km < 100.0 -> {
        val tenths = (km * 10).roundToInt()
        "${tenths / 10}.${tenths % 10} km"
    }
    else -> "${km.roundToInt()} km"
}

// region Category look

fun PlaceCategory.icon(): ImageVector = when (this) {
    PlaceCategory.Heritage -> Icons.Default.AccountBalance
    PlaceCategory.Religious -> Icons.Default.TempleHindu
    PlaceCategory.Museum -> Icons.Default.Museum
    PlaceCategory.Nature -> Icons.Default.Park
    PlaceCategory.Waterfall -> Icons.Default.WaterDrop
    PlaceCategory.Lake -> Icons.Default.Water
    PlaceCategory.Viewpoint -> Icons.Default.Landscape
    PlaceCategory.Market -> Icons.Default.Storefront
    PlaceCategory.Experience -> Icons.Default.LocalActivity
    PlaceCategory.Other -> Icons.Default.Place
}

private fun PlaceCategory.baseColor(): Color = when (this) {
    PlaceCategory.Heritage -> Color(0xFFB4541E)   // terracotta
    PlaceCategory.Religious -> Color(0xFFD96C00)  // saffron
    PlaceCategory.Museum -> Color(0xFF6A4C9C)
    PlaceCategory.Nature -> Color(0xFF2E7D32)
    PlaceCategory.Waterfall -> Color(0xFF0277BD)
    PlaceCategory.Lake -> Color(0xFF00838F)
    PlaceCategory.Viewpoint -> Color(0xFF5B7F1A)
    PlaceCategory.Market -> Color(0xFFC2185B)
    PlaceCategory.Experience -> Color(0xFF8D6E00)
    PlaceCategory.Other -> Color(0xFF546E7A)
}

/** Category accent, lightened on dark backgrounds so icons keep enough contrast. */
@Composable
fun PlaceCategory.color(): Color {
    val base = baseColor()
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    return if (isDark) lerp(base, Color.White, 0.45f) else base
}

@Composable
fun CategoryIcon(category: PlaceCategory, modifier: Modifier = Modifier, size: Dp = 44.dp) {
    val color = category.color()
    Box(
        modifier = modifier
            .size(size)
            .background(color.copy(alpha = 0.14f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(category.icon(), contentDescription = category.label, tint = color, modifier = Modifier.size(size * 0.52f))
    }
}

@Composable
fun HiddenGemBadge(modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        shape = CircleShape,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(start = 6.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text("Hidden gem", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

// endregion

// region Filters

const val FILTER_ALL = "all"
private const val FILTER_MUST_SEE = "must_see"
private const val FILTER_GEMS = "gems"
private const val FILTER_CATEGORY_PREFIX = "cat:"

@Immutable
data class PlaceFilterOption(val key: String, val label: String, val count: Int, val icon: ImageVector?)

/**
 * Filters worth offering for these results. Must-see / hidden gem only appear when the results
 * have both kinds, and categories only when there is more than one.
 */
fun placeFilterOptions(places: List<TouristPlace>): List<PlaceFilterOption> {
    val options = mutableListOf(PlaceFilterOption(FILTER_ALL, "All", places.size, null))
    val gems = places.count { it.isHiddenGem }
    if (gems in 1 until places.size) {
        options += PlaceFilterOption(FILTER_MUST_SEE, "Must-see", places.size - gems, Icons.Default.Star)
        options += PlaceFilterOption(FILTER_GEMS, "Hidden gems", gems, Icons.Default.AutoAwesome)
    }
    val byCategory = places.groupingBy { it.placeCategory }.eachCount()
    if (byCategory.size > 1) {
        byCategory.entries
            .sortedWith(compareByDescending<Map.Entry<PlaceCategory, Int>> { it.value }.thenBy { it.key.ordinal })
            .forEach { (category, count) ->
                options += PlaceFilterOption(FILTER_CATEGORY_PREFIX + category.key, category.label, count, category.icon())
            }
    }
    return options
}

fun List<TouristPlace>.filteredBy(key: String): List<TouristPlace> = when {
    key == FILTER_MUST_SEE -> filterNot { it.isHiddenGem }
    key == FILTER_GEMS -> filter { it.isHiddenGem }
    key.startsWith(FILTER_CATEGORY_PREFIX) -> {
        val category = PlaceCategory.from(key.removePrefix(FILTER_CATEGORY_PREFIX))
        filter { it.placeCategory == category }
    }
    else -> this
}

/** Horizontally scrolling filter chips. Hidden when there's nothing to filter. */
@Composable
fun PlaceFilterRow(
    options: List<PlaceFilterOption>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (options.size <= 1) return
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(options, key = { it.key }) { option ->
            FilterChip(
                selected = option.key == selectedKey,
                onClick = { onSelect(option.key) },
                label = { Text("${option.label} · ${option.count}", maxLines = 1) },
                leadingIcon = option.icon?.let { icon -> { Icon(icon, contentDescription = null, Modifier.size(18.dp)) } }
            )
        }
    }
}

// endregion

/**
 * Header for a results page: where we searched, what was found and a save action.
 * The save action is an icon button so it never collides with the title on narrow screens.
 */
@Composable
fun ResultsHeader(
    location: Location,
    places: List<TouristPlace>,
    onSave: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = location.name.ifBlank { "Selected location" },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val gems = places.count { it.isHiddenGem }
            Text(
                text = when (places.size) {
                    0 -> "No places found nearby"
                    1 -> "1 place to explore"
                    else -> "${places.size} places to explore"
                } + if (gems > 0) " · $gems hidden ${if (gems == 1) "gem" else "gems"}" else "",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (onSave != null && places.isNotEmpty()) {
            Spacer(Modifier.width(8.dp))
            FilledTonalIconButton(onClick = onSave) {
                Icon(Icons.Default.BookmarkAdd, contentDescription = "Save this trip")
            }
        }
    }
}

/** "Heritage · 2.0 km away" */
@Composable
fun PlaceMetaText(place: TouristPlace, modifier: Modifier = Modifier) {
    val distance = formatDistance(place.distanceFromMain)
    Text(
        text = listOf(place.placeCategory.label, if (distance.isEmpty()) "" else "$distance away")
            .filter { it.isNotEmpty() }
            .joinToString(" · "),
        style = MaterialTheme.typography.labelLarge,
        color = place.placeCategory.color(),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

/** Address line, with a note when the location couldn't be checked on Google Maps. */
@Composable
fun PlaceAddress(place: TouristPlace, modifier: Modifier = Modifier) {
    val address = place.description.ifBlank { place.location.address }.takeIf { it != place.name }.orEmpty()
    if (address.isBlank() && place.verified) return
    Column(modifier) {
        if (address.isNotBlank()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Place,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = address,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (!place.verified) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                Icon(
                    Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Approximate location",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Two equal buttons, single-line labels: safe on narrow screens and with large fonts. */
@Composable
fun PlaceActions(onDirections: () -> Unit, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val padding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
        FilledTonalButton(onClick = onDirections, modifier = Modifier.weight(1f), contentPadding = padding) {
            Icon(Icons.Default.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Directions", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(onClick = onOpen, modifier = Modifier.weight(1f), contentPadding = padding) {
            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Google Maps", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** A tourist place in the results list. Tapping the card opens it in Google Maps. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TouristPlaceCard(
    place: TouristPlace,
    onOpen: () -> Unit,
    onDirections: () -> Unit,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        onClick = onOpen,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                CategoryIcon(place.placeCategory)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = place.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        itemVerticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        PlaceMetaText(place)
                        if (place.isHiddenGem) HiddenGemBadge()
                    }
                }
            }
            if (place.whyVisit.isNotBlank()) {
                Text(
                    text = place.whyVisit,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }
            PlaceAddress(place, Modifier.padding(top = 10.dp))
            PlaceActions(onDirections = onDirections, onOpen = onOpen, modifier = Modifier.padding(top = 12.dp))
        }
    }
}

/** Results as a list, with the data attribution the results must be shown with. */
@Composable
fun PlacesList(
    places: List<TouristPlace>,
    attribution: String?,
    onOpen: (TouristPlace) -> Unit,
    onDirections: (TouristPlace) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(places, key = { it.id }) { place ->
            TouristPlaceCard(place = place, onOpen = { onOpen(place) }, onDirections = { onDirections(place) })
        }
        item(key = "footer") {
            PlacesFooter(attribution = attribution, hasApproximate = places.any { !it.verified })
        }
    }
}

@Composable
private fun PlacesFooter(attribution: String?, hasApproximate: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (hasApproximate) {
            Text(
                text = "Places marked \"Approximate location\" couldn't be matched on Google Maps, so their pin may be a little off.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        if (attribution != null) {
            // Google's terms: results that use Google Maps data must show "Google Maps".
            Text(
                text = attribution,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Centered icon + title + message + optional actions. Used for empty, error and info states. */
@Composable
fun StatusMessage(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    actions: @Composable ColumnScope.() -> Unit = {}
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .background(iconTint.copy(alpha = 0.12f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(36.dp))
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        actions()
    }
}

/** Empty state for a results list (e.g. a saved trip whose places were all removed). */
@Composable
fun NoPlacesMessage(modifier: Modifier = Modifier) {
    StatusMessage(
        icon = Icons.Default.Place,
        title = "Nothing here yet",
        message = "There are no places in this list.",
        modifier = modifier
    )
}

/** Shown when a filter matches nothing (e.g. after removing places from a saved trip). */
@Composable
fun NoFilterMatchMessage(onShowAll: () -> Unit, modifier: Modifier = Modifier) {
    StatusMessage(
        icon = Icons.Default.SearchOff,
        title = "Nothing in this filter",
        message = "No places match this filter.",
        modifier = modifier
    ) {
        TextButton(onClick = onShowAll) { Text("Show all places") }
    }
}
