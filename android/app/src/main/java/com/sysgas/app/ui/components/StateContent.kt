package com.sysgas.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sysgas.app.core.UiState
import com.sysgas.app.ui.theme.Danger
import com.sysgas.app.ui.theme.InkMuted
import com.sysgas.app.ui.theme.JadeDark
import com.sysgas.app.ui.theme.Line
import com.sysgas.app.ui.theme.SysgasTheme

/**
 * Muestra cargando / error / contenido con una transición suave. La animación se identifica por
 * la forma del estado (no por los datos), así un refresco de datos actualiza en su lugar sin
 * volver a animar la entrada.
 */
@Composable
fun <T> StateContent(
    state: UiState<T>,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    loading: @Composable () -> Unit = { SkeletonBlock() },
    content: @Composable (T) -> Unit,
) {
    AnimatedContent(
        targetState = state,
        contentKey = { s ->
            when (s) {
                UiState.Loading -> "loading"
                is UiState.Error -> "error"
                is UiState.Success -> "content"
            }
        },
        transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
        label = "stateContent",
        modifier = modifier,
    ) { target ->
        when (target) {
            UiState.Loading -> loading()
            is UiState.Error -> ErrorState(message = target.message, onRetry = onRetry)
            is UiState.Success -> content(target.data)
        }
    }
}

/** Bloque gris que "respira" mientras carga. */
@Composable
fun SkeletonBlock(
    modifier: Modifier = Modifier,
    height: Dp = 96.dp,
) {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val alpha = transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "skeletonAlpha",
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .semantics { contentDescription = "Cargando" }
            .graphicsLayer { this.alpha = alpha.value } // lectura en la fase de dibujo
            .clip(MaterialTheme.shapes.large)
            .background(Line),
    )
}

@Composable
fun ErrorState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    MessageState(
        icon = Icons.Outlined.CloudOff,
        iconTint = Danger,
        title = "No pudimos cargar esto",
        body = message,
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
        action = { SysgasSecondaryButton(text = "Reintentar", onClick = onRetry) },
    )
}

@Composable
fun EmptyState(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    MessageState(
        icon = Icons.Outlined.Inbox,
        iconTint = JadeDark,
        title = title,
        body = body,
        modifier = modifier,
        action = action,
    )
}

@Composable
private fun MessageState(
    icon: ImageVector,
    iconTint: androidx.compose.ui.graphics.Color,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SysgasTheme.spacing.sm),
        modifier = modifier
            .fillMaxWidth()
            .padding(SysgasTheme.spacing.xl),
    ) {
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(40.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Text(body, style = MaterialTheme.typography.bodyMedium, color = InkMuted, textAlign = TextAlign.Center)
        if (action != null) {
            Spacer(Modifier.height(SysgasTheme.spacing.sm))
            action()
        }
    }
}
