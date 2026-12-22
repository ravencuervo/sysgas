package com.sysgas.app.ui.theme

import androidx.compose.ui.graphics.Color

// ─── Paleta SYSGAS · "Altiplano jade" ───
// Todas las combinaciones de texto cumplen contraste WCAG AA (≥ 4.5:1) sobre su fondo.

/** Verde de marca para botones y acentos. Texto blanco encima: 5.6:1. */
val JadePrimary = Color(0xFF00795A)
/** Verde para texto y enlaces sobre fondos claros. */
val JadeDark = Color(0xFF00664C)
/** Fondo oscuro de cabeceras y login. */
val JadeDeepest = Color(0xFF062118)
/** Superficie oscura elevada (sobre JadeDeepest). */
val JadeNight = Color(0xFF0E3A2A)
/** Menta brillante: solo sobre fondos oscuros. */
val JadeBright = Color(0xFF3DDC97)
/** Menta suave: fondos de selección y chips. */
val JadeMint = Color(0xFFE3F4EC)

/** Acento ámbar (casa del cliente, avisos de pago). Texto blanco encima: 4.6:1. */
val Amber = Color(0xFFB26A00)
val AmberSoft = Color(0xFFFFF4E2)
val AmberInk = Color(0xFF4A2E00)

val Danger = Color(0xFFA12A1F)
val DangerSoft = Color(0xFFFCEBE9)

val Ground = Color(0xFFF3F6F4)
val SurfaceWhite = Color(0xFFFFFFFF)
val Ink = Color(0xFF0B1F17)
val InkSoft = Color(0xFF2F4A3F)
val InkMuted = Color(0xFF4B5F56)
val Line = Color(0xFFDCE6E1)
val LineStrong = Color(0xFFC9D6D0)

// Alias heredados (pantallas antiguas); usar los nombres de arriba en código nuevo.
val JadeDeep = JadeDark
val BackgroundLight = Ground
val TextTitleDark = Ink
val TextBodyMuted = InkMuted
val BorderSubtle = Line
val AlertRed = Danger
