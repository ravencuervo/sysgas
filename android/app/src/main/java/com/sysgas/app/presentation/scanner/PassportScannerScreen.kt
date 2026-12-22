package com.sysgas.app.presentation.scanner

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.NoPhotography
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Scale
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.sysgas.app.domain.model.GasCapacity
import com.sysgas.app.domain.model.PassportData
import com.sysgas.app.domain.model.PassportEvent
import com.sysgas.app.ui.components.SysgasCard
import com.sysgas.app.ui.components.SysgasPrimaryButton
import com.sysgas.app.ui.components.SysgasSecondaryButton
import com.sysgas.app.ui.theme.Amber
import com.sysgas.app.ui.theme.AmberSoft
import com.sysgas.app.ui.theme.Danger
import com.sysgas.app.ui.theme.DangerSoft
import com.sysgas.app.ui.theme.Ink
import com.sysgas.app.ui.theme.InkMuted
import com.sysgas.app.ui.theme.InkSoft
import com.sysgas.app.ui.theme.JadeBright
import com.sysgas.app.ui.theme.JadeDark
import com.sysgas.app.ui.theme.JadeDeepest
import com.sysgas.app.ui.theme.JadeMint
import com.sysgas.app.ui.theme.JadePrimary
import com.sysgas.app.ui.theme.SysgasTheme
import java.util.Locale
import java.util.concurrent.Executors
import androidx.compose.ui.tooling.preview.Preview as ComposePreview

@Composable
fun PassportScannerScreen(
    onVerifyWeight: (capacity: GasCapacity, tareKg: Double?) -> Unit,
    viewModel: ScannerViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var hasCamera by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var askedOnce by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCamera = granted
    }
    LaunchedEffect(Unit) {
        if (!hasCamera && !askedOnce) {
            askedOnce = true
            launcher.launch(Manifest.permission.CAMERA)
        }
    }

    ScannerContent(
        state = state,
        cameraSlot = {
            if (hasCamera) {
                CameraQrPreview(onQrDetected = viewModel::onQrDetected, modifier = Modifier.fillMaxSize())
            } else {
                CameraPermissionNeeded(onAllow = { launcher.launch(Manifest.permission.CAMERA) })
            }
        },
        onManualCodeChange = viewModel::onManualCodeChange,
        onSearch = viewModel::searchManual,
        onRetry = viewModel::retry,
        onClear = viewModel::clear,
        onVerifyWeight = onVerifyWeight,
    )
}

@Composable
fun ScannerContent(
    state: ScannerUiState,
    cameraSlot: @Composable () -> Unit,
    onManualCodeChange: (String) -> Unit,
    onSearch: () -> Unit,
    onRetry: () -> Unit,
    onClear: () -> Unit,
    onVerifyWeight: (GasCapacity, Double?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = SysgasTheme.spacing
    Column(
        verticalArrangement = Arrangement.spacedBy(spacing.md),
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(spacing.lg),
    ) {
        Column {
            Text("Pasaporte del balón", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
            Text(
                "Escanea el QR del balón para ver su historia y su tara antes de recibirlo.",
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted,
            )
        }

        // Visor de cámara con marco de enfoque
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp)
                .clip(MaterialTheme.shapes.large)
                .background(JadeDeepest),
        ) {
            cameraSlot()
            Box(
                Modifier
                    .size(170.dp)
                    .border(BorderStroke(3.dp, JadeBright), MaterialTheme.shapes.medium),
            )
        }

        OutlinedTextField(
            value = state.manualCode,
            onValueChange = onManualCodeChange,
            label = { Text("¿No lee? Escribe el código") },
            placeholder = { Text("CIL-PU-10-00001") },
            singleLine = true,
            trailingIcon = {
                IconButton(onClick = onSearch, enabled = state.manualCode.isNotBlank()) {
                    Icon(Icons.Outlined.Search, contentDescription = "Buscar código")
                }
            },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearch() }),
            modifier = Modifier.fillMaxWidth(),
        )

        AnimatedContent(
            targetState = state.result,
            contentKey = { it::class },
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "scanResult",
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        ) { result ->
            when (result) {
                ScanResult.Idle -> Hint()
                is ScanResult.Searching -> Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(spacing.md)) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp, color = JadePrimary)
                    Spacer(Modifier.width(spacing.md))
                    Text("Buscando ${result.code}…", style = MaterialTheme.typography.bodyMedium)
                }
                is ScanResult.Found -> PassportCard(result.passport, onVerifyWeight, onClear)
                is ScanResult.NotFound -> Notice(
                    color = AmberSoft, tint = Amber, icon = Icons.Outlined.ErrorOutline,
                    title = "Balón no registrado",
                    body = "El código ${result.code} no está en SYSGAS. Si te lo quieren entregar, pide otro balón con pasaporte.",
                    action = { SysgasSecondaryButton(text = "Escanear otro", onClick = onClear) },
                )
                is ScanResult.Failed -> Notice(
                    color = DangerSoft, tint = Danger, icon = Icons.Outlined.ErrorOutline,
                    title = "No pudimos consultar",
                    body = result.message,
                    action = { SysgasSecondaryButton(text = "Reintentar", onClick = onRetry) },
                )
            }
        }
    }
}

@Composable
private fun Hint() {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
        Icon(Icons.Outlined.QrCodeScanner, contentDescription = null, tint = JadePrimary)
        Spacer(Modifier.width(12.dp))
        Text("Apunta al código QR pegado en el balón.", style = MaterialTheme.typography.bodyMedium, color = InkSoft)
    }
}

@Composable
private fun Notice(
    color: Color,
    tint: Color,
    icon: ImageVector,
    title: String,
    body: String,
    action: @Composable () -> Unit,
) {
    Surface(shape = MaterialTheme.shapes.large, color = color, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = tint)
                Spacer(Modifier.width(10.dp))
                Text(title, style = MaterialTheme.typography.titleSmall, color = Ink)
            }
            Text(body, style = MaterialTheme.typography.bodySmall, color = InkSoft)
            action()
        }
    }
}

@Composable
private fun PassportCard(passport: PassportData, onVerifyWeight: (GasCapacity, Double?) -> Unit, onClear: () -> Unit) {
    SysgasCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .background(JadeMint, CircleShape),
            ) {
                Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = JadePrimary)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Balón registrado", style = MaterialTheme.typography.labelMedium, color = JadeDark)
                Text(passport.cylinderCode, style = MaterialTheme.typography.titleMedium, color = Ink)
            }
        }
        HorizontalDivider()
        DataRow("Capacidad", passport.capacity?.label ?: "Sin registro")
        DataRow("Tara (balón vacío)", passport.tareKg?.let(::kg) ?: "Sin registro")
        DataRow("Lleno debe pesar", passport.expectedFullKg?.let(::kg) ?: "Sin registro")
        DataRow("Estado", passport.status)
        DataRow("Envasado por", passport.plant)
        DataRow("Último llenado", passport.lastFilledAt ?: "Sin registro")

        if (passport.events.isNotEmpty()) {
            HorizontalDivider()
            Text("Historial", style = MaterialTheme.typography.titleSmall)
            passport.events.takeLast(5).reversed().forEach { EventRow(it) }
        }

        passport.capacity?.let { cap ->
            SysgasPrimaryButton(
                text = "Verificar el peso de este balón",
                onClick = { onVerifyWeight(cap, passport.tareKg) },
                leadingIcon = { Icon(Icons.Outlined.Scale, contentDescription = null) },
            )
        }
        SysgasSecondaryButton(text = "Escanear otro", onClick = onClear)
    }
}

@Composable
private fun EventRow(event: PassportEvent) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            Modifier
                .padding(top = 6.dp)
                .size(8.dp)
                .background(if (event.ok) JadePrimary else Danger, CircleShape),
        )
        Spacer(Modifier.width(10.dp))
        Column {
            Text(event.event, style = MaterialTheme.typography.bodyMedium, color = Ink)
            Text(event.date, style = MaterialTheme.typography.bodySmall, color = InkMuted)
        }
    }
}

@Composable
private fun DataRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = InkMuted, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.titleSmall, color = Ink)
    }
}

private fun kg(v: Double) = String.format(Locale.US, "%.2f kg", v)

@Composable
private fun CameraPermissionNeeded(onAllow: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
        Icon(Icons.Outlined.NoPhotography, contentDescription = null, tint = Color.White, modifier = Modifier.size(36.dp))
        Spacer(Modifier.height(8.dp))
        Text("Necesitamos la cámara para leer el QR", color = Color.White, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(8.dp))
        SysgasPrimaryButton(text = "Permitir cámara", onClick = onAllow)
    }
}

@OptIn(ExperimentalGetImage::class)
@Composable
private fun CameraQrPreview(onQrDetected: (String) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnQr by rememberUpdatedState(onQrDetected)
    var cameraError by remember { mutableStateOf(false) }

    val executor = remember { Executors.newSingleThreadExecutor() }
    val scanner = remember {
        BarcodeScanning.getClient(BarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build())
    }
    DisposableEffect(Unit) {
        onDispose {
            runCatching { ProcessCameraProvider.getInstance(context).get().unbindAll() }
            scanner.close()
            executor.shutdown()
        }
    }

    if (cameraError) {
        Text("No se pudo abrir la cámara. Escribe el código abajo.", color = Color.White, modifier = Modifier.padding(24.dp))
        return
    }

    AndroidView(
        modifier = modifier.semantics { contentDescription = "Cámara apuntando al código QR" },
        factory = { ctx ->
            val previewView = PreviewView(ctx)
            val providerFuture = ProcessCameraProvider.getInstance(ctx)
            providerFuture.addListener({
                try {
                    val provider = providerFuture.get()
                    val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
                    val analysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                    analysis.setAnalyzer(executor) { proxy ->
                        val media = proxy.image
                        if (media == null) {
                            proxy.close()
                            return@setAnalyzer
                        }
                        scanner.process(InputImage.fromMediaImage(media, proxy.imageInfo.rotationDegrees))
                            .addOnSuccessListener { codes -> codes.firstOrNull()?.rawValue?.let { currentOnQr(it) } }
                            .addOnCompleteListener { proxy.close() }
                    }
                    provider.unbindAll()
                    provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
                } catch (e: Exception) {
                    cameraError = true
                }
            }, ContextCompat.getMainExecutor(ctx))
            previewView
        },
    )
}

@ComposePreview(showBackground = true, widthDp = 390, heightDp = 1100)
@Composable
private fun ScannerPreview() {
    SysgasTheme {
        ScannerContent(
            state = ScannerUiState(
                result = ScanResult.Found(
                    PassportData(
                        cylinderCode = "CIL-PU-10-00042", capacity = GasCapacity.KG10, tareKg = 11.5, grossWeightKg = 21.5,
                        status = "LLENO", plant = "Planta de ejemplo", lastFilledAt = "20/12/2026 09:10",
                        events = listOf(PassportEvent("20/12/2026 09:10", "Envasado", true)),
                    ),
                ),
            ),
            cameraSlot = { Box(Modifier.fillMaxSize().background(JadeDeepest)) },
            onManualCodeChange = {}, onSearch = {}, onRetry = {}, onClear = {}, onVerifyWeight = { _, _ -> },
        )
    }
}
