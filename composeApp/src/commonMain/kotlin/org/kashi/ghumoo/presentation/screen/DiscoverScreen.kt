package org.kashi.ghumoo.presentation.screen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.kashi.ghumoo.presentation.component.StatusMessage
import org.kashi.ghumoo.presentation.viewmodel.PlacesStatus

/**
 * Shown while tourist places are being fetched. Handles every outcome of the search so the
 * user is never left on an endless spinner: progress, error (with retry) and "nothing found".
 */
@Composable
fun DiscoverScreen(
    status: PlacesStatus,
    onRetry: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    CenteredScrollable(modifier) {
        AnimatedContent(
            targetState = status,
            contentKey = { it::class },
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "discover-status"
        ) { state ->
            when (state) {
                is PlacesStatus.Error -> StatusMessage(
                    icon = Icons.Default.CloudOff,
                    iconTint = MaterialTheme.colorScheme.error,
                    title = state.title,
                    message = state.message
                ) {
                    ActionButtons(
                        primaryLabel = "Try again",
                        onPrimary = onRetry,
                        secondaryLabel = "Change location",
                        onSecondary = onCancel
                    )
                }

                is PlacesStatus.Empty -> StatusMessage(
                    icon = Icons.Default.SearchOff,
                    title = "No places found",
                    message = "We couldn't find tourist spots near ${state.locationName}. Try a bigger city or a well-known landmark nearby."
                ) {
                    ActionButtons(primaryLabel = "Search another place", onPrimary = onCancel)
                }

                is PlacesStatus.LocatingUser -> LoadingContent(
                    title = "Finding your location",
                    message = "This usually takes a few seconds.",
                    onCancel = onCancel
                )

                is PlacesStatus.Loading -> LoadingContent(
                    title = "Discovering places",
                    message = "Finding the best spots around ${state.locationName.ifBlank { "you" }}. This can take up to 20 seconds.",
                    onCancel = onCancel
                )

                // Success is handled by navigation; these only show for a moment during the transition.
                PlacesStatus.Success, PlacesStatus.Idle -> LoadingContent(
                    title = "Discovering places",
                    message = "Almost there…",
                    onCancel = onCancel
                )
            }
        }
    }
}

/** Centers [content] when it fits and lets it scroll when it doesn't (small screens, large fonts). */
@Composable
private fun CenteredScrollable(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

@Composable
private fun ActionButtons(
    primaryLabel: String,
    onPrimary: () -> Unit,
    secondaryLabel: String? = null,
    onSecondary: () -> Unit = {}
) {
    // Stacked full-width buttons: they can never overlap, whatever the screen width or font size.
    Column(
        modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(onClick = onPrimary, modifier = Modifier.fillMaxWidth()) { Text(primaryLabel) }
        if (secondaryLabel != null) {
            OutlinedButton(onClick = onSecondary, modifier = Modifier.fillMaxWidth()) { Text(secondaryLabel) }
        }
    }
}

@Composable
private fun LoadingContent(title: String, message: String, onCancel: () -> Unit) {
    val transition = rememberInfiniteTransition(label = "discover")
    val pulse by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(120.dp)) {
            Box(
                Modifier
                    .size(120.dp)
                    .scale(pulse)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f), CircleShape)
            )
            CircularProgressIndicator(modifier = Modifier.size(88.dp), strokeWidth = 3.dp)
            Icon(
                imageVector = Icons.Default.TravelExplore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp)
            )
        }
        Spacer(Modifier.height(28.dp))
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
        TextButton(onClick = onCancel) { Text("Cancel") }
    }
}
