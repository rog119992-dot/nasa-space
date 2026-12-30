package shadow.space.demo

import android.os.Build
import android.widget.ImageView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.catalog.components.LiquidButton
import com.kyant.backdrop.catalog.components.LiquidSlider
import com.kyant.backdrop.catalog.components.LiquidToggle
import kotlin.math.roundToInt

@Composable
private fun Caption(value: String, argb: Int, size: Int = 15, modifier: Modifier = Modifier, strong: Boolean = false) {
    BasicText(value, modifier, style = TextStyle(color = Color(argb), fontSize = size.sp,
        fontWeight = if (strong) FontWeight.Medium else FontWeight.Normal),
        maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun Mark(kind: String, argb: Int, modifier: Modifier) {
    key(kind) {
        AndroidView(factory = { Ink(it, kind, argb) }, modifier = modifier, update = { it.tint(argb) })
    }
}

@Composable
private fun Panel(a: MainActivity, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(a.radius.dp)).background(Color(a.card))
        .padding(horizontal = 17.dp, vertical = 3.dp), content = content)
}

@Composable
private fun Section(a: MainActivity, title: String) {
    Caption(title, a.ink, 17, Modifier.padding(start = 4.dp, top = 23.dp, bottom = 10.dp), true)
}

@Composable
private fun Split() {
    Spacer(Modifier.fillMaxWidth().height(1.dp).background(Color(0x1E898989)))
}

@Composable
private fun SettingRow(a: MainActivity, title: String, action: (() -> Unit)? = null, trailing: @Composable () -> Unit) {
    val interactive = if (action == null) Modifier else Modifier.clickable(onClick = action)
    Row(Modifier.fillMaxWidth().heightIn(min = 57.dp).then(interactive), verticalAlignment = Alignment.CenterVertically) {
        Caption(title, a.ink, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Box(Modifier.widthIn(max = 170.dp)) { trailing() }
    }
}

@Composable
fun Pages(a: MainActivity, page: Int, backdrop: Backdrop, modifier: Modifier) {
    val home = rememberScrollState()
    val apps = rememberScrollState()
    val settings = rememberScrollState()
    val state = when (page) { 0 -> home; 1 -> apps; else -> settings }
    val s = a.s
    Column(modifier.fillMaxSize().verticalScroll(state).padding(start = 19.dp, end = 19.dp, top = 32.dp, bottom = 130.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            if (page == 0) {
                PortraitArt(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)),
                    dark = a.theme == 1, description = s.avatarDesc)
                Spacer(Modifier.width(10.dp))
            }
            Caption(when (page) { 0 -> s.appName; 1 -> s.tabApps; else -> s.tabSettings }, a.ink, if (page == 0) 25 else 33, strong = true)
            if (page == 0) {
                Spacer(Modifier.width(7.dp))
                Column(Modifier.rotate(5f).size(18.dp, 31.dp).background(Color(0xFFB74835), RoundedCornerShape(4.dp)),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Caption(s.badgeTop, -1, 10); Caption(s.badgeBottom, -1, 10)
                }
            }
            Spacer(Modifier.weight(1f))
            if (page == 0 || page == 1) {
                val moon = page == 0
                LiquidButton(onClick = { if (moon) a.save("theme", if (a.theme == 1) 0 else 1) else a.picker() },
                    backdrop = backdrop, surfaceColor = Color(a.card).copy(alpha = .64f),
                    modifier = Modifier.size(48.dp).semantics { contentDescription = if (moon) s.toggleThemeDesc else s.addAppDesc }) {
                    Mark(if (moon) "moon" else "plus", a.ink, Modifier.requiredSize(23.dp))
                }
            }
        }
        Spacer(Modifier.height(23.dp))
        when (page) {
            0 -> Overview(a)
            1 -> Applications(a, backdrop)
            else -> Preferences(a, backdrop)
        }
    }
}

@Composable
private fun Overview(a: MainActivity) {
    val s = a.s
    val ok = a.error == null && a.ready && a.phase == "ACTIVE"
    val state = when {
        ok -> s.statusActive
        a.error != null || a.phase == "ERROR" -> s.statusError
        a.ready -> s.statusInactive
        else -> s.statusNotReady
    }
    val shape = RoundedCornerShape(a.radius.dp)
    Row(Modifier.fillMaxWidth().height(196.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.weight(1.14f).fillMaxHeight().clip(shape).background(Color(a.wash)).clickable { a.details() }) {
            Mark(if (ok) "ring" else "brush", a.jade, Modifier.align(Alignment.BottomEnd).offset(12.dp, 23.dp).size(131.dp))
            Column(Modifier.padding(17.dp, 19.dp)) {
                Caption(state, a.jade, 24, strong = true)
                Spacer(Modifier.height(6.dp))
                Caption(if (ok) s.engineReady else "${s.viewDetails}  ${s.chevron}", a.jade, 13)
            }
        }
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(s.myApps to a.clones.size, s.running to a.live.size).forEach { (label, count) ->
                Column(Modifier.weight(1f).fillMaxWidth().clip(shape).background(Color(a.card)).clickable { a.open(1) }
                    .padding(horizontal = 17.dp), verticalArrangement = Arrangement.Center) {
                    Caption("$label  ${s.chevron}", a.muted, 14)
                    Caption(count.toString(), a.ink, 29, strong = true)
                }
            }
        }
    }
    if (a.opt("scene")) {
        Spacer(Modifier.height(16.dp))
        Box(Modifier.fillMaxWidth().height(136.dp).clip(shape).background(Color(a.card))
            .clickable { a.save("poem", (a.poem + 1) % s.verses.size) }) {
            PortraitArt(Modifier.align(Alignment.CenterEnd).fillMaxHeight().aspectRatio(1f), dark = a.theme == 1)
            androidx.compose.foundation.Canvas(Modifier.matchParentSize()) {
                drawRect(androidx.compose.ui.graphics.Brush.horizontalGradient(
                    0f to Color(a.card), .44f to Color(a.card),
                    .72f to Color(a.card).copy(alpha = .78f), 1f to Color(a.card).copy(alpha = .04f)))
            }
            Column(Modifier.padding(18.dp, 21.dp)) {
                Caption(s.bannerTag, a.muted, 11)
                Spacer(Modifier.height(9.dp))
                Caption(s.verses.getOrElse(a.poem) { s.verses.first() }, a.ink, 16, strong = true)
                Spacer(Modifier.height(14.dp))
                Caption(s.bannerSubtitle, a.muted, 11)
            }
        }
    }
    Section(a, s.sectionOverview)
    Panel(a, Modifier.clickable { a.details() }) {
        SettingRow(a, s.deviceModel) { Caption(Build.MODEL, a.muted, 14) }; Split()
        SettingRow(a, s.systemVersion) { Caption("Android ${Build.VERSION.RELEASE}", a.muted, 14) }; Split()
        SettingRow(a, s.cpuArch) { Caption(Build.SUPPORTED_ABIS.firstOrNull() ?: "—", a.muted, 14) }; Split()
        VersionRow(a, s.appVersion)
    }
}

@Composable
private fun VersionRow(a: MainActivity, label: String) {
    val version = remember(a) { runCatching { a.packageManager.getPackageInfo(a.packageName, 0).versionName }.getOrNull() ?: "—" }
    SettingRow(a, label) { Caption(version, a.muted, 14) }
}

@Composable
private fun Applications(a: MainActivity, backdrop: Backdrop) {
    val s = a.s
    Panel(a) {
        if (a.clones.isEmpty()) {
            val canAdd = a.ready && a.error == null
            Column(Modifier.fillMaxWidth().clickable { if (canAdd) a.picker() else a.details() }
                .padding(vertical = 42.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Caption(if (canAdd) s.emptyReadyTitle else s.emptyUnavailTitle, a.ink, 18)
                Spacer(Modifier.height(7.dp))
                Caption(if (canAdd) s.emptyReadyHint else "${s.emptyUnavailHint}  ${s.chevron}", a.muted, 14)
            }
        }
        a.clones.sortedWith(compareBy({ DefaultGames.order(it.packageName) }, { it.userId })).forEachIndexed { index, clone ->
            val pkg = clone.packageName
            val user = clone.userId
            key(pkg, user) {
                val failed = "$pkg:$user" in a.failed
                val running = !failed && "$pkg:$user" in a.live
                val pm = a.packageManager
                val app = remember(pkg) { runCatching { pm.getApplicationInfo(pkg, 0) }.getOrNull() }
                val name = remember(app, pkg) { runCatching { app?.loadLabel(pm)?.toString() }.getOrNull() ?: pkg }
                if (index > 0) Split()
                Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f).clickable { a.manage(name, pkg, user) }.heightIn(min = 50.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        AndroidView(factory = { context -> ImageView(context).apply {
                            setImageDrawable(runCatching { app?.loadIcon(pm) }.getOrNull() ?: pm.defaultActivityIcon)
                        } }, modifier = Modifier.size(44.dp))
                        Column(Modifier.weight(1f).padding(horizontal = 11.dp)) {
                            Caption(name, a.ink, 17, strong = true)
                            Spacer(Modifier.height(4.dp))
                            Caption(if (failed) s.stateFailed else if (running) s.stateRunning else s.stateStopped, if (failed) 0xffbf4939.toInt() else if (running) a.jade else a.muted, 12)
                        }
                    }
                    LiquidButton(onClick = { if (running) a.stop(pkg, user) else a.launch(pkg, user) }, backdrop = backdrop,
                        surfaceColor = Color(a.wash).copy(alpha = .55f), modifier = Modifier.height(40.dp)) {
                        Caption(if (failed) s.actionRetry else if (running) s.actionStop else s.actionLaunch, a.jade, 15, strong = true)
                    }
                }
            }
        }
    }
}

@Composable
private fun PreferenceSwitch(a: MainActivity, backdrop: Backdrop, title: String, id: String) {
    val selected = rememberUpdatedState(a.opt(id))
    SettingRow(a, title, { a.toggle(id) }) {
        LiquidToggle(selected = { selected.value }, onSelect = { if (a.opt(id) != it) a.toggle(id) },
            backdrop = backdrop, modifier = Modifier.semantics { contentDescription = title })
    }
}

@Composable
private fun PreferenceSlider(a: MainActivity, backdrop: Backdrop, title: String, id: String, value: Int, min: Int) {
    val range = min.toFloat()..32f
    var current by remember(id) { mutableFloatStateOf(value.toFloat().coerceIn(range)) }
    LaunchedEffect(value) { if (current.roundToInt() != value) current = value.toFloat().coerceIn(range) }
    SettingRow(a, title) {
        LiquidSlider(value = { current }, onValueChange = { next ->
            val old = current.roundToInt()
            current = next.coerceIn(range)
            if (current.roundToInt() != old) a.save(id, current.roundToInt())
        }, valueRange = range, visibilityThreshold = .01f, backdrop = backdrop,
            modifier = Modifier.width(146.dp).semantics { contentDescription = title })
    }
}

@Composable
private fun Preferences(a: MainActivity, backdrop: Backdrop) {
    val s = a.s
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        s.themes.forEachIndexed { i, name ->
            val chosen = i == a.theme
            LiquidButton(onClick = { a.save("theme", i) }, backdrop = backdrop,
                surfaceColor = if (chosen) Color(a.jade) else Color(a.wash).copy(alpha = .6f),
                modifier = Modifier.weight(1f).height(44.dp).semantics { selected = chosen }) {
                Caption(name, if (chosen) a.bg else a.jade, 13, strong = true)
            }
        }
    }
    Section(a, s.sectionLanguage)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        listOf("ar" to "العربية", "en" to "English").forEach { (code, label) ->
            val chosen = a.lang == code
            LiquidButton(onClick = { a.setLanguage(code) }, backdrop = backdrop,
                surfaceColor = if (chosen) Color(a.jade) else Color(a.wash).copy(alpha = .6f),
                modifier = Modifier.weight(1f).height(44.dp).semantics { selected = chosen }) {
                Caption(label, if (chosen) a.bg else a.jade, 14, strong = true)
            }
        }
    }
    Section(a, s.sectionAppearance)
    Panel(a) {
        PreferenceSlider(a, backdrop, s.cardRadius, "corner", a.radius, 8); Split()
        PreferenceSlider(a, backdrop, s.glassBlur, "blur", a.blur, 6); Split()
        PreferenceSwitch(a, backdrop, s.homeBanner, "scene"); Split()
        PreferenceSwitch(a, backdrop, s.navLabels, "labels")
    }
    Section(a, s.sectionMotion)
    Panel(a) {
        PreferenceSwitch(a, backdrop, s.launchAnim, "intro"); Split()
        PreferenceSwitch(a, backdrop, s.haptics, "touch"); Split()
        SettingRow(a, s.replayIntro, { a.splash() }) { Caption(s.chevron, a.muted, 21) }
    }
    Section(a, s.sectionUpdates)
    Panel(a) {
        SettingRow(a, s.checkUpdates, { a.checkForUpdates(silent = false) }) {
            Caption(if (a.checkingUpdate) "…" else s.chevron, a.jade, 19, strong = true)
        }; Split()
        PreferenceSwitch(a, backdrop, s.autoCheckUpdates, "auto_update")
    }
    Section(a, s.sectionAbout)
    Panel(a) {
        SettingRow(a, s.engineDetails, { a.details() }) { Caption(s.chevron, a.muted, 21) }; Split()
        VersionRow(a, s.appName)
    }
}
