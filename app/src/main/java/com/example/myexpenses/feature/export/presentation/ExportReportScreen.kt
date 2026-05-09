package com.example.myexpenses.feature.export.presentation

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myexpenses.core.ui.theme.AppColors
import com.example.myexpenses.core.ui.theme.BgBase
import com.example.myexpenses.feature.analytics.domain.InsightsRange
import com.example.myexpenses.feature.analytics.presentation.components.PeriodNavigator
import com.example.myexpenses.feature.analytics.presentation.components.TimeFilter
import com.example.myexpenses.feature.export.data.ReportRenderer
import com.example.myexpenses.feature.export.presentation.components.ReportPage
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportReportScreen(
    onNavigateBack: () -> Unit,
    viewModel: ExportReportViewModel = hiltViewModel()){
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val snackbarHost = remember { SnackbarHostState() }

    val graphicsLayer = rememberGraphicsLayer()
    var isExporting by rememberSaveable { mutableStateOf(false) }

    // Format choice is implicit: Week → PNG (chat-friendly snapshot),
    // Month/Year (and Custom) → PDF (document/report feel).
    val format = remember(state.range) {
        if (state.range is InsightsRange.Week) ExportFormat.PNG else ExportFormat.PDF
    }

    // FAB expand/collapse driven by scroll direction.
    // Expanded when at the top or scrolling up; collapsed while scrolling down,
    // so the FAB stays out of the way as the user reads through long reports.
    val scrollState = rememberScrollState()
    var fabExpanded by remember { mutableStateOf(true) }
    LaunchedEffect(scrollState) {
        var prev = scrollState.value
        snapshotFlow { scrollState.value }.collect { current ->
            // Small dead-zone (4px) so micro-jitter doesn't flicker the FAB.
            val delta = current - prev
            if (current == 0) fabExpanded = true
            else if (delta > 4) fabExpanded = false
            else if (delta < -4) fabExpanded = true
            prev = current
        }
    }

    Scaffold(
        containerColor = AppColors.Background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Export report",
                        style = MaterialTheme.typography.titleLarge,
                        color = AppColors.TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Rounded.ArrowBack, "Back", tint = AppColors.TextPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AppColors.Background),
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    if (isExporting) return@ExtendedFloatingActionButton
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    isExporting = true
                    scope.launch {
                        try {
                            val image = graphicsLayer.toImageBitmap().asAndroidBitmap()
                            val hint  = "MyExpenses-${state.periodLabel}"
                            val uri = when (format) {
                                ExportFormat.PNG -> ReportRenderer.savePng(context, image, hint)
                                ExportFormat.PDF -> ReportRenderer.savePdf(context, image, hint)
                            }
                            val chooser = Intent.createChooser(
                                ReportRenderer.shareIntent(uri, format.mimeType),
                                "Share report",
                            ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                            context.startActivity(chooser)
                        }
                        catch (t: Throwable) {
                            snackbarHost.showSnackbar("Couldn't export: ${t.message ?: "unknown error"}")
                        }
                        finally {
                            isExporting = false
                        }
                    }
                },
                expanded = fabExpanded,
                icon = {
                    Icon(Icons.Rounded.Download, contentDescription = "Download")
                },
                text = {
                    Text(
                        text = when {
                            isExporting-> "Exporting…"
                            format == ExportFormat.PNG -> "Download PNG"
                            else -> "Download PDF"
                        },
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                containerColor = AppColors.Primary,
                contentColor = BgBase,
            )
        },
        snackbarHost = {
            SnackbarHost(snackbarHost)
        }) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)) {
            // Controls — outside the captured layer so they don't appear in the export.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TimeFilter(
                    range = state.range,
                    onRangeChange = viewModel::onRangeChange,
                )
                PeriodNavigator(
                    label = state.periodLabel,
                    canGoBack = state.canGoBack,
                    canGoForward = state.canGoForward,
                    onBack = { viewModel.navigatePeriod(forward = false) },
                    onForward = { viewModel.navigatePeriod(forward = true) },
                )
            }

            // Scrollable preview that also records into graphicsLayer. The layer
            // captures the full Composable tree (no scroll clipping) so the
            // exported file contains the entire report, not just the viewport.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .systemBarsPadding()) {
                Box(
                    modifier = Modifier.drawWithContent {
                        graphicsLayer.record { this@drawWithContent.drawContent() }
                        drawLayer(graphicsLayer)
                    }){
                    ReportPage(state = state)
                }
            }
        }
    }
}

private enum class ExportFormat(val mimeType: String) {
    PNG("image/png"),
    PDF("application/pdf"),
}
