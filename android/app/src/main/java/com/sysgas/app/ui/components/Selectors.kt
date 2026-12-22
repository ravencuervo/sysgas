package com.sysgas.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sysgas.app.domain.model.GasCapacity
import com.sysgas.app.domain.model.PaymentMethod
import com.sysgas.app.ui.theme.Ink
import com.sysgas.app.ui.theme.InkMuted
import com.sysgas.app.ui.theme.JadeMint
import com.sysgas.app.ui.theme.JadePrimary
import com.sysgas.app.ui.theme.Line
import com.sysgas.app.ui.theme.SysgasTheme

/** Una opción del selector de balón: capacidad y su precio ya formateado ("S/ 48.00"). */
data class CapacityOption(val capacity: GasCapacity, val priceText: String)

/**
 * Selector de balón (5 / 10 / 45 kg) en tres columnas. Accesible como grupo de opciones
 * únicas: TalkBack anuncia "seleccionado" y el rol de radio.
 */
@Composable
fun CapacitySelector(
    options: List<CapacityOption>,
    selected: GasCapacity,
    onSelect: (GasCapacity) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(SysgasTheme.spacing.md),
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup(),
    ) {
        options.forEach { option ->
            val isSelected = option.capacity == selected
            SelectableTile(
                selected = isSelected,
                onClick = { onSelect(option.capacity) },
                modifier = Modifier.weight(1f),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                ) {
                    Text(
                        text = option.capacity.label,
                        style = MaterialTheme.typography.titleLarge,
                        color = Ink,
                    )
                    Spacer(Modifier.size(4.dp))
                    Text(option.priceText, style = MaterialTheme.typography.labelMedium, color = Ink)
                    Text(
                        text = option.capacity.useHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

/**
 * Selector de forma de pago contra entrega. No cobra nada: solo registra cómo pagará el
 * cliente al recibir el balón.
 */
@Composable
fun PaymentOptionSelector(
    options: List<PaymentMethod>,
    selected: PaymentMethod,
    onSelect: (PaymentMethod) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(SysgasTheme.spacing.sm),
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup(),
    ) {
        options.forEach { method ->
            val isSelected = method == selected
            SelectableTile(
                selected = isSelected,
                onClick = { onSelect(method) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    RadioDot(selected = isSelected)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(method.displayName, style = MaterialTheme.typography.titleSmall, color = Ink)
                        Text(method.hint, style = MaterialTheme.typography.bodySmall, color = InkMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectableTile(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val container by animateColorAsState(
        targetValue = if (selected) JadeMint else MaterialTheme.colorScheme.surface,
        label = "tileContainer",
    )
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = container,
        border = BorderStroke(if (selected) 2.dp else 1.5.dp, if (selected) JadePrimary else Line),
        modifier = modifier
            .heightIn(min = SysgasTheme.spacing.touch)
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
    ) {
        content()
    }
}

@Composable
private fun RadioDot(selected: Boolean, modifier: Modifier = Modifier) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (selected) 6.dp else 2.dp, if (selected) JadePrimary else InkMuted),
        modifier = modifier.size(20.dp),
    ) { Box(Modifier) }
}
