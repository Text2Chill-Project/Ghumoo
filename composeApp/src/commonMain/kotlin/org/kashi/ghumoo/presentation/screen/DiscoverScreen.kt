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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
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
                    title = "Exploring ${state.locationName.ifBlank { "around you" }}",
                    message = "This usually takes 15–25 seconds.",
                    onCancel = onCancel,
                    showSteps = true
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
private fun LoadingContent(
    title: String,
    message: String,
    onCancel: () -> Unit,
    showSteps: Boolean = false
) {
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
        if (showSteps) {
            Spacer(Modifier.height(24.dp))
            DiscoverySteps()
        }
        Spacer(Modifier.height(24.dp))
        TextButton(onClick = onCancel) { Text("Cancel") }
    }
}

/** What the backend works through, paced to its usual timing, so a long wait feels like progress. */
private val discoverySteps = listOf(
    0 to "Picking the must-see sights",
    5 to "Digging up hidden gems locals love",
    11 to "Checking each place on Google Maps",
    18 to "Sorting them by distance"
)
private const val SLOW_AFTER_S = 30

@Composable
private fun DiscoverySteps() {
    var elapsed by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000)
            elapsed++
        }
    }
    val current = discoverySteps.indexOfLast { (startsAt, _) -> elapsed >= startsAt }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            discoverySteps.forEachIndexed { index, (_, label) ->
                StepRow(label = label, state = when {
                    index < current -> StepState.Done
                    index == current -> StepState.Active
                    else -> StepState.Pending
                })
            }
            if (elapsed >= SLOW_AFTER_S) {
                Text(
                    text = "Taking a little longer than usual. Hang on…",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private enum class StepState { Done, Active, Pending }

@Composable
private fun StepRow(label: String, state: StepState) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
            when (state) {
                StepState.Done -> Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = "Done",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                StepState.Active -> CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                StepState.Pending -> Icon(
                    Icons.Default.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (state == StepState.Active) FontWeight.SemiBold else null,
            color = if (state == StepState.Pending) MaterialTheme.colorScheme.onSurfaceVariant
            else MaterialTheme.colorScheme.onSurface
        )
    }
}
