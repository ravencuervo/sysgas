package com.sysgas.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.sysgas.app.ui.theme.JadeDark
import com.sysgas.app.ui.theme.JadePrimary
import com.sysgas.app.ui.theme.Line
import com.sysgas.app.ui.theme.SysgasTheme

/**
 * Botón principal de SYSGAS (una acción por pantalla). Mientras [loading] es true muestra un
 * indicador y no acepta toques, para evitar pedidos duplicados.
 */
@Composable
fun SysgasPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.buttonColors(containerColor = JadePrimary),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = SysgasTheme.spacing.button)
            .semantics { if (loading) contentDescription = "$text, procesando" },
    ) {
        ButtonContent(text = text, loading = loading, leadingIcon = leadingIcon)
    }
}

/** Botón secundario con borde, para acciones alternativas. */
@Composable
fun SysgasSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.5.dp, Line),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = JadeDark),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = SysgasTheme.spacing.button),
    ) {
        ButtonContent(text = text, loading = false, leadingIcon = leadingIcon)
    }
}

/** Acción de texto (enlaces como "Cambiar", "Reintentar"). Alto mínimo táctil de 48 dp. */
@Composable
fun SysgasTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TextButton(
        onClick = onClick,
        colors = ButtonDefaults.textButtonColors(contentColor = JadeDark),
        modifier = modifier.heightIn(min = SysgasTheme.spacing.touch),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun RowScope.ButtonContent(
    text: String,
    loading: Boolean,
    leadingIcon: (@Composable () -> Unit)?,
) {
    if (loading) {
        CircularProgressIndicator(
            color = MaterialTheme.colorScheme.onPrimary,
            strokeWidth = 2.5.dp,
            modifier = Modifier.size(22.dp),
        )
    } else {
        if (leadingIcon != null) {
            leadingIcon()
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}
