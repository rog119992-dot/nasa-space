package shadow.space.demo

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.widget.ImageView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.catalog.components.LiquidBottomTab
import com.kyant.backdrop.catalog.components.LiquidBottomTabs
import com.kyant.backdrop.catalog.components.LiquidButton
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.RoundedRectangular
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

private data class AppItem(val pkg: String, val label: String, val icon: Drawable)

@Composable
private fun UiText(text: String, color: Int, size: Int = 15, weight: FontWeight = FontWeight.Normal,
                   modifier: Modifier = Modifier, maxLines: Int = 1) {
    BasicText(text, modifier, style = TextStyle(color = Color(color), fontSize = size.sp, fontWeight = weight),
        maxLines = maxLines, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun GlassPanel(backdrop: Backdrop, color: Int, radius: Int, modifier: Modifier,
                       content: @Composable BoxScope.() -> Unit) {
    val r = with(LocalDensity.current) { radius.dp.toPx() }
    val shape = remember(r) { RoundedRectangular(r) }
    Box(modifier
        .drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                vibrancy()
                blur(16.dp.toPx())
                lens(18.dp.toPx(), 22.dp.toPx(), chromaticAberration = true)
            },
            highlight = { Highlight.Default },
            shadow = { Shadow() },
            innerShadow = { InnerShadow(radius = 10.dp, alpha = .28f) },
            onDrawSurface = { drawRect(Color(color).copy(alpha = .84f)) }
        )
        .clip(RoundedCornerShape(radius.dp))
        .clickable(interactionSource = null, indication = null) { },
        content = content
    )
}

@Composable
fun MoranRoot(a: MainActivity) {
    val backdrop = rememberLayerBackdrop()
    val s = a.s
    val direction = if (a.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides direction) {
    Box(Modifier.fillMaxSize().background(Color(a.bg))) {
        // Only the wallpaper is captured into the sampling layer. Controls live
        // outside it; self-sampling the same layer causes recursive rendering.
        Box(Modifier.fillMaxSize().layerBackdrop(backdrop).background(Color(a.bg))) {
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                listOf(Color(a.bg), Color(a.bg), Color(a.wash).copy(alpha = .42f))
            )))
        }
        Pages(a, a.page, backdrop, Modifier.fillMaxSize())

        if (a.overlay.isEmpty()) {
        LiquidBottomTabs(
            selectedTabIndex = { a.page },
            onTabSelected = { if (a.page != it) a.open(it) },
            backdrop = backdrop,
            tabsCount = 3,
            accentColor = Color(a.jade),
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .padding(horizontal = 18.dp).padding(bottom = 18.dp).zIndex(2f)
        ) {
            val labels = listOf(s.tabHome, s.tabApps, s.tabSettings)
            val icons = listOf("home", "apps", "settings")
            repeat(3) { i ->
                LiquidBottomTab(onClick = { a.open(i) }) {
                    AndroidView(factory = { Ink(it, icons[i], a.ink) },
                        modifier = Modifier.size(26.dp),
                        update = { it.tint(a.ink) })
                    if (a.opt("labels")) {
                        BasicText(labels[i], style = TextStyle(Color(a.ink), 12.sp))
                    }
                }
            }
        }

        }

        Box(Modifier.fillMaxSize().zIndex(3f)) {
            when (a.overlay) {
                "picker" -> PickerOverlay(a, backdrop)
                "details" -> DetailsOverlay(a, backdrop)
                "manage" -> ManageOverlay(a, backdrop)
                "update" -> UpdateOverlay(a, backdrop)
                "splash" -> SplashOverlay(a)
            }
        }
    }
    }
}

@Composable
private fun ModalScrim(onDismiss: () -> Unit, content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.fillMaxSize().zIndex(3f).imePadding().background(Color(0x3A0A1816)).clickable(
        interactionSource = null, indication = null, onClick = onDismiss
    ), content = content)
}

@Composable
private fun PickerOverlay(a: MainActivity, backdrop: Backdrop) {
    var query by remember { mutableStateOf("") }
    var apps by remember { mutableStateOf<List<AppItem>?>(null) }
    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) {
            try {
                val pm = a.packageManager
                val map = LinkedHashMap<String, AppItem>()
                val list = pm.queryIntentActivities(
                    Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0
                )
                for (ri in list) {
                    val pkg = ri.activityInfo.packageName
                    if (pkg != a.packageName && pkg !in map) {
                        map[pkg] = AppItem(pkg, ri.loadLabel(pm).toString(), ri.loadIcon(pm))
                    }
                }
                val collator = java.text.Collator.getInstance(if (a.isRtl) Locale("ar") else Locale.ENGLISH)
                map.values.sortedWith { x, y -> collator.compare(x.label, y.label) }
            } catch (_: Throwable) { emptyList() }
        }
    }
    ModalScrim({ if (a.overlay == "picker") a.dismiss() }) {
        val existing = a.clones.map { it.packageName }.toSet()
        GlassPanel(backdrop, a.card, 32,
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(.94f)
                .padding(horizontal = 10.dp, vertical = 12.dp)) {
            Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 12.dp)) {
                Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                    UiText(a.s.addApp, a.ink, 21, FontWeight.Medium, Modifier.weight(1f))
                    BasicText(a.s.close, Modifier.clickable { a.dismiss() },
                        style = TextStyle(Color(a.jade), 16.sp))
                }
                Spacer(Modifier.height(9.dp))
                Row(Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(15.dp))
                    .background(Color(a.ink).copy(alpha = .07f)).padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    val text = if (query.isEmpty()) a.s.searchHint else query
                    Box(Modifier.weight(1f)) {
                        if (query.isEmpty()) UiText(text, a.muted, 15)
                        BasicTextField(value = query, onValueChange = { query = it },
                            singleLine = true, textStyle = TextStyle(color = Color(a.ink), fontSize = 15.sp),
                            cursorBrush = SolidColor(Color(a.jade)), modifier = Modifier.fillMaxWidth())
                    }
                }
                Spacer(Modifier.height(8.dp))
                val all = apps
                if (all == null) {
                    Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        UiText(a.s.loadingApps, a.muted, 14)
                    }
                } else {
                    val q = query.trim().lowercase(Locale.ROOT)
                    val filtered = remember(all, q) {
                        if (q.isEmpty()) all else all.filter { it.label.lowercase(Locale.ROOT).contains(q) || it.pkg.lowercase(Locale.ROOT).contains(q) }
                    }
                    if (filtered.isEmpty()) {
                        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                            UiText(if (all.isEmpty()) a.s.noAppsFound else a.s.noMatchingApps, a.muted, 14)
                        }
                    } else {
                        LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
                            items(filtered, key = { it.pkg }) { item ->
                                val added = item.pkg in existing
                                Row(Modifier.fillMaxWidth().height(64.dp)
                                    .clickable(enabled = !added) { a.addOne(item.pkg) },
                                    verticalAlignment = Alignment.CenterVertically) {
                                    AndroidView(factory = { ctx -> ImageView(ctx) },
                                        modifier = Modifier.size(42.dp),
                                        update = { it.setImageDrawable(item.icon) })
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        UiText(item.label, a.ink, 16, FontWeight.Medium)
                                        Spacer(Modifier.height(3.dp))
                                        UiText(item.pkg, a.muted, 11)
                                    }
                                    UiText(if (added) a.s.added else "＋", if (added) a.muted else a.jade, 15)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailsOverlay(a: MainActivity, backdrop: Backdrop) {
    val maxSheetHeight = LocalConfiguration.current.screenHeightDp.dp * .82f
    ModalScrim({ if (a.overlay == "details") a.dismiss() }) {
        GlassPanel(backdrop, a.card, 30, Modifier.align(Alignment.Center).fillMaxWidth()
            .padding(horizontal = 20.dp).heightIn(max = maxSheetHeight)) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(22.dp)) {
                UiText(a.s.engineDetails, a.ink, 21, FontWeight.Medium)
                Spacer(Modifier.height(12.dp))
                InfoRow(a.s.engineLabel, if (a.ready) "SpaceCore (${a.s.initialized})" else a.s.notReady, a)
                InfoRow(a.s.authStatus, a.phase.ifEmpty { a.s.unknown }, a)
                a.error?.let {
                    Spacer(Modifier.height(8.dp))
                    UiText(it, a.ink, 13, maxLines = 4)
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LiquidButton(onClick = { a.refresh() }, backdrop = backdrop,
                        surfaceColor = Color(a.wash).copy(alpha = .58f), modifier = Modifier.weight(1f)) {
                        UiText(a.s.reload, a.jade, 15, FontWeight.Medium)
                    }
                    LiquidButton(onClick = { a.dismiss() }, backdrop = backdrop,
                        surfaceColor = Color(a.wash).copy(alpha = .58f), modifier = Modifier.weight(1f)) {
                        UiText(a.s.close, a.jade, 15, FontWeight.Medium)
                    }
                }
                Spacer(Modifier.height(8.dp))
                LiquidButton(onClick = { a.restartEngine() }, backdrop = backdrop,
                    surfaceColor = Color(a.wash).copy(alpha = .42f), modifier = Modifier.fillMaxWidth()) {
                    UiText(a.s.restartEngine, a.jade, 14, FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String, a: MainActivity) {
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        UiText(label, a.muted, 14, modifier = Modifier.weight(1f))
        UiText(value, a.ink, 14)
    }
}

@Composable
private fun ManageOverlay(a: MainActivity, backdrop: Backdrop) {
    val maxSheetHeight = LocalConfiguration.current.screenHeightDp.dp * .82f
    var confirmDelete by remember(a.managePkg, a.manageUser) { mutableStateOf(false) }
    ModalScrim({ if (a.overlay == "manage") a.dismiss() }) {
        GlassPanel(backdrop, a.card, 30, Modifier.align(Alignment.BottomCenter).fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 12.dp).heightIn(max = maxSheetHeight)) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(22.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        UiText(a.manageTitle, a.ink, 20, FontWeight.Medium)
                        Spacer(Modifier.height(4.dp))
                        UiText("${a.s.instancePrefix} ${a.manageUser}", a.muted, 12)
                    }
                    BasicText(a.s.close, Modifier.clickable { a.dismiss() }, style = TextStyle(Color(a.jade), 16.sp))
                }
                Spacer(Modifier.height(16.dp))
                if (!confirmDelete) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LiquidButton(onClick = { a.launch(a.managePkg, a.manageUser) }, backdrop = backdrop,
                            surfaceColor = Color(a.wash).copy(alpha = .58f), modifier = Modifier.weight(1f)) {
                            UiText(a.s.actionLaunch, a.jade, 15, FontWeight.Medium)
                        }
                        LiquidButton(onClick = { a.stop(a.managePkg, a.manageUser) }, backdrop = backdrop,
                            surfaceColor = Color(a.wash).copy(alpha = .58f), modifier = Modifier.weight(1f)) {
                            UiText(a.s.actionStop, a.jade, 15, FontWeight.Medium)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    LiquidButton(onClick = { confirmDelete = true }, backdrop = backdrop,
                        surfaceColor = Color(0xFFB74835).copy(alpha = .22f), modifier = Modifier.fillMaxWidth()) {
                        UiText(a.s.deleteInstance, 0xFFB74835.toInt(), 15, FontWeight.Medium)
                    }
                } else {
                    UiText(a.s.confirmDeleteMsg(a.manageTitle, a.manageUser), a.ink, 16, FontWeight.Medium)
                    Spacer(Modifier.height(6.dp))
                    UiText(a.s.deleteHint, a.muted, 13, maxLines = 3)
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LiquidButton(onClick = { confirmDelete = false }, backdrop = backdrop,
                            surfaceColor = Color(a.wash).copy(alpha = .58f), modifier = Modifier.weight(1f)) {
                            UiText(a.s.cancel, a.jade, 15, FontWeight.Medium)
                        }
                        LiquidButton(onClick = { a.delete(a.managePkg, a.manageUser) }, backdrop = backdrop,
                            surfaceColor = Color(0xFFB74835).copy(alpha = .30f), modifier = Modifier.weight(1f)) {
                            UiText(a.s.confirmDelete, 0xFFB74835.toInt(), 15, FontWeight.Medium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateOverlay(a: MainActivity, backdrop: Backdrop) {
    val info = a.updateInfo ?: return
    val current = remember(a) { AppUpdater.currentVersion(a) }
    val maxSheetHeight = LocalConfiguration.current.screenHeightDp.dp * .82f
    ModalScrim({ if (!a.downloadingUpdate && a.overlay == "update") a.dismiss() }) {
        GlassPanel(backdrop, a.card, 30, Modifier.align(Alignment.Center).fillMaxWidth()
            .padding(horizontal = 20.dp).heightIn(max = maxSheetHeight)) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(22.dp)) {
                UiText(a.s.updateAvailableTitle, a.ink, 21, FontWeight.Medium)
                Spacer(Modifier.height(10.dp))
                UiText(a.s.newVersionLabel(info.version), a.jade, 15, FontWeight.Medium)
                Spacer(Modifier.height(4.dp))
                UiText(a.s.currentVersionLabel(current), a.muted, 13)
                if (info.notes.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                        .background(Color(a.ink).copy(alpha = .06f)).padding(12.dp)) {
                        UiText(info.notes, a.ink, 13, maxLines = 10)
                    }
                }
                if (a.downloadingUpdate) {
                    Spacer(Modifier.height(14.dp))
                    val pct = (a.downloadProgress * 100f).toInt().coerceIn(0, 100)
                    UiText(a.s.downloadingUpdate(pct), a.jade, 14, FontWeight.Medium)
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                        .background(Color(a.ink).copy(alpha = .12f))) {
                        Box(Modifier.fillMaxWidth(a.downloadProgress.coerceIn(0.02f, 1f)).fillMaxHeight()
                            .clip(RoundedCornerShape(4.dp)).background(Color(a.jade)))
                    }
                }
                a.updateError?.let {
                    Spacer(Modifier.height(10.dp))
                    UiText(a.s.updateError(it), 0xFFB74835.toInt(), 13, maxLines = 4)
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!a.downloadingUpdate) {
                        LiquidButton(onClick = { a.dismiss() }, backdrop = backdrop,
                            surfaceColor = Color(a.wash).copy(alpha = .58f), modifier = Modifier.weight(1f)) {
                            UiText(a.s.later, a.jade, 15, FontWeight.Medium)
                        }
                    }
                    val actionLabel = when {
                        a.downloadingUpdate -> "${(a.downloadProgress * 100f).toInt()}%"
                        a.downloadedApk != null && !AppUpdater.canInstall(a) -> a.s.allowInstallPermission
                        a.downloadedApk != null -> a.s.installUpdate
                        else -> a.s.updateNow
                    }
                    LiquidButton(
                        onClick = { if (!a.downloadingUpdate) a.startUpdateDownload() },
                        backdrop = backdrop,
                        surfaceColor = Color(a.jade),
                        modifier = Modifier.weight(1f)
                    ) {
                        UiText(actionLabel, a.bg, 15, FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@Composable
private fun SplashOverlay(a: MainActivity) {
    val desc = a.s.splashDesc
    AndroidView(factory = { Overture(it, a.bg, a.ink, a.jade) { if (a.overlay == "splash") a.dismiss() } },
        modifier = Modifier.fillMaxSize(), update = { it.contentDescription = desc })
}
