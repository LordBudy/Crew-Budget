package com.ucepro.inventorycontrol.core.presentation.screens.report

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.ucepro.inventorycontrol.core.pdf.sharePdf
import com.ucepro.inventorycontrol.core.pdf.PdfMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.min

private const val ZOOM = 1.35f
private const val MAX_RENDER_WIDTH_DP = 1400

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfPreviewScreen(
    vm: ReportViewModel,
    mode: String,   // приходит из NavArg как строка
    from: Long,
    to: Long,
    title: String,
    onBack: () -> Unit
) {
    val ctx = LocalContext.current
    val pdfMode = remember(mode) { PdfMode.from(mode) }

    var file by remember { mutableStateOf<File?>(null) }
    var pfd by remember { mutableStateOf<ParcelFileDescriptor?>(null) }
    var renderer by remember { mutableStateOf<PdfRenderer?>(null) }

    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    // ✅ ключевой фикс: PdfRenderer не любит параллельные openPage()
    val renderMutex = remember { Mutex() }

    fun closeRenderer() {
        try { renderer?.close() } catch (_: Throwable) {}
        try { pfd?.close() } catch (_: Throwable) {}
        renderer = null
        pfd = null
    }

    LaunchedEffect(pdfMode, from, to, title) {
        loading = true
        error = null

        // ✅ чтобы UI не рисовал старые битмапы в момент закрытия renderer
        renderer = null
        pfd = null
        file = null

        closeRenderer()

        try {
            val f = when (pdfMode) {
                PdfMode.STOCK -> vm.buildStockPdf(ctx)
                PdfMode.ARCHIVE -> vm.buildArchivedStockPdf(ctx)
                PdfMode.SALES -> vm.buildSalesPdf(ctx, from, to, title.ifBlank { "Отчёт" })
            }
            file = f

            val d = ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY)
            val r = PdfRenderer(d)
            pfd = d
            renderer = r
        } catch (t: Throwable) {
            error = t.message ?: "Ошибка формирования PDF"
        } finally {
            loading = false
        }
    }

    DisposableEffect(Unit) {
        onDispose { closeRenderer() }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(title.ifBlank { "Просмотр PDF" }) },
                navigationIcon = { TextButton(onClick = onBack) { Text("Назад") } },
                actions = {
                    TextButton(
                        enabled = file != null && !loading,
                        onClick = { file?.let { sharePdf(ctx, it) } }
                    ) { Text("Поделиться") }
                }
            )
        }
    ) { padding ->
        when {
            loading -> {
                Column(
                    Modifier.padding(padding).padding(16.dp).fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text("Готовим PDF…")
                }
            }

            error != null -> {
                Column(
                    Modifier.padding(padding).padding(16.dp).fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Ошибка:", color = MaterialTheme.colorScheme.error)
                    Text(error ?: "")
                    Button(onClick = onBack) { Text("Назад") }
                }
            }

            renderer == null -> {
                Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Не удалось открыть PDF.")
                }
            }

            else -> {
                val r = renderer!!
                val pages = remember(r) { (0 until r.pageCount).toList() }

                LazyColumn(
                    modifier = Modifier.padding(padding).fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(pages, key = { it }) { index ->
                        PdfPageCard(
                            renderer = r,
                            pageIndex = index,
                            mutex = renderMutex
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfPageCard(
    renderer: PdfRenderer,
    pageIndex: Int,
    mutex: Mutex
) {
    val density = LocalDensity.current
    val config = LocalConfiguration.current

    // ✅ делаем страницу шире экрана на ZOOM → текст визуально крупнее
    val screenWidthPx = with(density) { config.screenWidthDp.dp.toPx() }
    val targetWidthPx = (screenWidthPx * ZOOM).toInt()

    // ✅ ограничитель по ширине рендера (защита от OOM)
    val maxRenderWidthPx = with(density) { MAX_RENDER_WIDTH_DP.dp.toPx().toInt() }
    val renderWidthPx = min(targetWidthPx, maxRenderWidthPx)

    val bmpState = produceState<Bitmap?>(initialValue = null, key1 = renderer, key2 = pageIndex, key3 = renderWidthPx) {
        value = withContext(Dispatchers.IO) {
            mutex.withLock {
                val page = renderer.openPage(pageIndex)
                try {
                    val scale = min(3f, renderWidthPx.toFloat() / page.width.toFloat()) // 3f — чтобы не улететь в память
                    val w = maxOf(1, (page.width * scale).toInt())
                    val h = maxOf(1, (page.height * scale).toInt())

                    Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { bmp ->
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    }
                } finally {
                    page.close()
                }
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f))
    ) {
        // ✅ горизонтальный скролл, потому что картинка шире экрана (ZOOM)
        val scroll = rememberScrollState()

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .horizontalScroll(scroll)
                .padding(10.dp)
        ) {
            val bmp = bmpState.value
            if (bmp == null) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            } else {
                // ✅ фиксированный зум: задаём ширину больше экрана
                val targetWidthDp = (config.screenWidthDp * ZOOM).dp

                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "page_${pageIndex + 1}",
                    modifier = Modifier.width(targetWidthDp)
                )
            }
        }
    }
}
