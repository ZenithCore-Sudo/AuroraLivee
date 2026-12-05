package com.aurora.live

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.*

private val Glass = Color(0x1AFFFFFF)
private val GlassBorder = Color(0x26FFFFFF)
private val BaseTop = Color(0xFF0C0529)
private val BaseBottom = Color(0xFF040612)

// ============ ROOT ============
@Composable
fun AppRoot(vm: MainVM, onShare: (String) -> Unit) {
    var tab by remember { mutableIntStateOf(0) }
    val wave = rememberWave(vm.level, !vm.paused, vm.s)
    var flash by remember { mutableStateOf(false) }
    LaunchedEffect(vm.flashAt) { if (vm.flashAt > 0 && vm.s.alertFlash) { flash = true; delay(900); flash = false } }
    Box(Modifier.fillMaxSize()) {
        Background(vm.s, vm.level, vm.paused)
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            Box(Modifier.weight(1f)) {
                Crossfade(tab, label = "tab") { t ->
                    when (t) {
                        0 -> LiveScreen(vm, wave, onShare)
                        1 -> SoundsScreen(vm)
                        2 -> SearchScreen(vm)
                        3 -> HistoryScreen(vm, onShare)
                        else -> SettingsScreen(vm)
                    }
                }
                if (tab == 0) HoldButton(vm.paused, vm.s.animations, Modifier.align(Alignment.BottomEnd).padding(end = 8.dp, bottom = 4.dp)) { vm.toggleHold() }
            }
            NavBar(tab) { tab = it }
        }
        val fa by animateFloatAsState(if (flash) 1f else 0f, tween(250), label = "fa")
        Box(Modifier.fillMaxSize().alpha(fa).border(8.dp, Brush.linearGradient(listOf(Magenta, Purple, Blue)), RoundedCornerShape(0.dp)))
    }
}

// ============ BACKGROUNDS ============
@Composable
fun Background(s: Settings, level: Float, paused: Boolean) {
    val t = rememberInfiniteTransition(label = "bg")
    val p by t.animateFloat(0f, 1f, infiniteRepeatable(tween(60000, easing = LinearEasing)), label = "p")
    val tm = if (s.animations) p else 0f
    val lv by animateFloatAsState(if (paused) 0f else level, tween(200), label = "lv")
    val parts = remember {
        val r = Random(7)
        List(48) { floatArrayOf(r.nextFloat(), r.nextFloat(), 1.5f + r.nextFloat() * 4f, (1 + r.nextInt(3)).toFloat(), r.nextFloat() * 6.28f, r.nextInt(3).toFloat()) }
    }
    Canvas(Modifier.fillMaxSize()) {
        val cols = listOf(Blue, Purple, Magenta)
        val w = size.width; val h = size.height; val tau = (2 * PI).toFloat()
        drawRect(Brush.verticalGradient(listOf(Pal.t.top, Pal.t.bottom)))
        fun blob(c: Color, x: Float, y: Float, r: Float, a: Float) =
            drawCircle(Brush.radialGradient(listOf(c.copy(alpha = a), Color.Transparent), Offset(x, y), r), r, Offset(x, y))
        when (s.bg) {
            "particles" -> parts.take(s.particles.toInt()).forEach { q ->
                val y = (q[1] - tm * q[3]).let { it - floor(it) }
                val x = q[0] + 0.04f * sin(tm * tau * 3 + q[4])
                val a = (0.3f + 0.2f * sin(tm * tau * 6 + q[4])) * (0.7f + 0.8f * lv)
                val r = q[2].dp.toPx() * (1f + lv * 0.8f)
                val c = cols[q[5].toInt()]
                drawCircle(c.copy(alpha = a * 0.25f), r * 3f, Offset(x * w, y * h))
                drawCircle(c.copy(alpha = a.coerceAtMost(1f)), r, Offset(x * w, y * h))
            }
            "grid" -> {
                val sp = 30.dp.toPx()
                var gy = sp / 2
                while (gy < h) {
                    var gx = sp / 2
                    while (gx < w) {
                        val d = hypot(gx - w / 2, gy - h * 0.2f)
                        val a = 0.07f + 0.3f * (0.5f + 0.5f * sin(d / 70f - tm * tau * 12)) * (0.35f + 0.65f * lv)
                        drawCircle(lerp(Blue, Magenta, gy / h).copy(alpha = a), 1.6.dp.toPx(), Offset(gx, gy))
                        gx += sp
                    }
                    gy += sp
                }
            }
            "mesh" -> {
                val a = tm * tau; val g = 0.25f + 0.3f * lv
                blob(Purple, w * (0.1f + 0.12f * sin(a)), h * 0.08f, w * 0.85f, g)
                blob(Blue, w * 0.95f, h * (0.5f + 0.05f * sin(a)), w * 0.7f, g * 0.8f)
                blob(Magenta, w * (0.35f + 0.15f * sin(a + 4)), h * 1.02f, w * 0.95f, g)
            }
            "midnight" -> blob(Purple, w * 0.1f, h * 0.05f, w * 0.9f, 0.15f)
            else -> {}
        }
        if (s.bg != "plain") blob(Purple, w / 2, 0f, w * 0.9f, 0.1f + 0.2f * lv)
        if (s.bgDim > 0f) drawRect(Color.Black.copy(alpha = s.bgDim))
    }
}

// ============ WAVES ============
class WaveState { var amp by mutableFloatStateOf(0f); var phase by mutableFloatStateOf(0f) }

@Composable
fun rememberWave(level: Float, active: Boolean, s: Settings): WaveState {
    val target = rememberUpdatedState(if (active) level else 0f)
    val ws = remember { WaveState() }
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) withFrameNanos { now ->
            val dt = if (last == 0L) 0.016f else ((now - last) / 1_000_000_000f).coerceAtMost(0.05f)
            last = now
            val tg = (target.value * s.micGain).coerceIn(0f, 1f).pow(0.8f)
            ws.amp += (tg - ws.amp) * (if (tg > ws.amp) 0.4f else 0.07f)
            if (s.animations) ws.phase += dt * s.waveSpeed * (1.4f + ws.amp * 7f)
        }
    }
    return ws
}

@Composable
fun Wave(ws: WaveState, style: String, hMul: Float, modifier: Modifier) {
    when (style) {
        "bars" -> BarsWave(ws, hMul, modifier)
        "dots" -> DotsWave(ws, hMul, modifier)
        else -> FlowWave(ws, hMul, modifier)
    }
}

@Composable
fun FlowWave(ws: WaveState, hMul: Float, modifier: Modifier) = Canvas(modifier) {
    val w = size.width; val mid = size.height / 2f; val maxA = size.height * 0.42f * hMul
    val cols = listOf(Blue, Purple, Magenta)
    val line = Brush.horizontalGradient(cols, 0f, w)
    val fill = Brush.horizontalGradient(cols.map { it.copy(alpha = 0.22f) }, 0f, w)
    val layers = listOf(
        floatArrayOf(1.6f, 1.0f, 1.00f, 3.5f, 1.00f), floatArrayOf(2.3f, -1.4f, 0.70f, 2.5f, 0.70f),
        floatArrayOf(3.2f, 1.9f, 0.45f, 2.0f, 0.45f), floatArrayOf(1.1f, -0.7f, 0.85f, 2.0f, 0.35f)
    )
    layers.forEachIndexed { k, L ->
        val path = Path()
        var x = 0f
        while (x <= w) {
            val env = sin(PI * x / w).toFloat().coerceAtLeast(0f).pow(1.4f)
            val y = mid + sin(x / w * L[0] * 2f * PI.toFloat() + ws.phase * L[1] + k * 1.7f) * maxA * (0.06f + 0.94f * ws.amp) * L[2] * env
            if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
            x += 4f
        }
        if (k == 0) drawPath(Path().apply { addPath(path); lineTo(w, mid); lineTo(0f, mid); close() }, fill)
        drawPath(path, line, alpha = L[4], style = Stroke(L[3].dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun BarsWave(ws: WaveState, hMul: Float, modifier: Modifier) = Canvas(modifier) {
    val n = 36; val gap = size.width / n; val bw = gap * 0.5f
    for (i in 0 until n) {
        val env = sin(PI * (i + 0.5f) / n).toFloat().pow(1.2f)
        val hh = (6.dp.toPx() + size.height * 0.85f * hMul * (0.06f + 0.94f * ws.amp) * env * (0.45f + 0.55f * abs(sin(ws.phase * 1.3f + i * 0.55f)))).coerceAtMost(size.height)
        drawRoundRect(lerp(Blue, Magenta, i / (n - 1f)), Offset(i * gap + (gap - bw) / 2, (size.height - hh) / 2), Size(bw, hh), CornerRadius(bw / 2))
    }
}

@Composable
fun DotsWave(ws: WaveState, hMul: Float, modifier: Modifier) = Canvas(modifier) {
    val n = 28; val gap = size.width / n; val mid = size.height / 2
    for (i in 0 until n) {
        val env = sin(PI * (i + 0.5f) / n).toFloat().pow(1.1f)
        val r = 3.dp.toPx() + size.height * 0.12f * hMul * (0.06f + 0.94f * ws.amp) * env * (0.5f + 0.5f * sin(ws.phase * 1.6f + i * 0.6f))
        val y = mid + sin(ws.phase + i * 0.4f) * size.height * 0.2f * hMul * (0.06f + 0.94f * ws.amp) * env
        drawCircle(lerp(Blue, Magenta, i / (n - 1f)), r, Offset((i + 0.5f) * gap, y))
    }
}

// ============ LIVE ============
@Composable
fun WaveHero(vm: MainVM, wave: WaveState) {
    val s = vm.s
    Box(Modifier.fillMaxWidth().height(170.dp)) {
        Wave(wave, s.waveStyle, s.waveHeight, Modifier.fillMaxSize())
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            StatusDot(!vm.paused); Spacer(Modifier.width(7.dp))
            Text(if (vm.paused) "On hold" else "Listening", fontSize = 13.sp, color = Color.White.copy(0.75f))
            Spacer(Modifier.weight(1f))
            Row(Modifier.clip(RoundedCornerShape(50)).background(Glass).border(1.dp, GlassBorder, RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(if (vm.btName != null) Blue else Color.White.copy(0.3f)))
                Spacer(Modifier.width(7.dp)); Text(vm.btName ?: "Silent", fontSize = 12.sp, maxLines = 1)
            }
        }
    }
}

@Composable
fun LiveScreen(vm: MainVM, wave: WaveState, onShare: (String) -> Unit) {
    val s = vm.s
    var langMenu by remember { mutableStateOf(false) }
    val clip = LocalClipboardManager.current
    Column(Modifier.fillMaxSize()) {
        if (s.waveTop) WaveHero(vm, wave)
        if (vm.status.isNotBlank()) Text(vm.status, color = Color(0xFFFF9CEB), fontSize = 12.sp, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(top = if (s.waveTop) 0.dp else 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box {
                Chip(LANGUAGES.firstOrNull { it.first == s.lang }?.second ?: s.lang) { langMenu = true }
                DropdownMenu(langMenu, { langMenu = false }) {
                    LANGUAGES.forEach { (code, name) -> DropdownMenuItem(text = { Text(name) }, onClick = { vm.setLang(code); langMenu = false }) }
                }
            }
            Chip("A−") { s.textSize = (s.textSize - 2f).coerceAtLeast(14f) }
            Chip("A+") { s.textSize = (s.textSize + 2f).coerceAtMost(72f) }
            Chip("Copy") { clip.setText(AnnotatedString(vm.transcript())) }
            Chip("Share") { onShare(vm.transcript()) }
            Chip("Clear") { vm.clear() }
        }
        Spacer(Modifier.height(6.dp))
        LabelRow(vm.labels)
        Transcript(vm, Modifier.weight(1f).fillMaxWidth().padding(horizontal = 20.dp))
        if (!s.waveTop) WaveHero(vm, wave)
    }
}

@Composable
fun Chip(text: String, onClick: () -> Unit) = Box(
    Modifier.clip(RoundedCornerShape(50)).background(Glass).border(1.dp, GlassBorder, RoundedCornerShape(50)).clickable { onClick() }.padding(horizontal = 14.dp, vertical = 8.dp)
) { Text(text, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1) }

@Composable
fun StatusDot(live: Boolean) {
    val t = rememberInfiniteTransition(label = "dot")
    val a by t.animateFloat(1f, 0.3f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "a")
    Box(Modifier.size(8.dp).alpha(if (live) a else 1f).clip(CircleShape).background(if (live) Color(0xFF4ADE80) else Color(0xFFFF7ADF)))
}

@Composable
fun LabelRow(labels: List<LabelDef>) {
    Box(Modifier.fillMaxWidth().height(48.dp), contentAlignment = Alignment.CenterStart) {
        if (labels.isEmpty()) Text("Sounds will appear here", color = Color.White.copy(0.35f), fontSize = 13.sp, modifier = Modifier.padding(start = 20.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            items(labels, key = { it.key }) { l ->
                val st = remember { MutableTransitionState(false).apply { targetState = true } }
                AnimatedVisibility(st, enter = scaleIn(spring(Spring.DampingRatioMediumBouncy)) + fadeIn()) {
                    val pulse = rememberInfiniteTransition(label = "chip")
                    val sc by pulse.animateFloat(1f, if (l.alert) 1.07f else 1.02f, infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "sc")
                    val edge = if (l.alert) Brush.linearGradient(listOf(Magenta, Purple)) else Brush.linearGradient(listOf(Blue, Purple))
                    Row(Modifier.scale(sc).clip(RoundedCornerShape(50)).background(Glass).border(1.5.dp, edge, RoundedCornerShape(50)).padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(l.emoji, fontSize = 16.sp); Spacer(Modifier.width(7.dp)); Text(l.name, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

fun fontFam(k: String) = when (k) { "serif" -> FontFamily.Serif; "mono" -> FontFamily.Monospace; "cursive" -> FontFamily.Cursive; else -> FontFamily.SansSerif }
fun fontW(k: String) = when (k) { "light" -> FontWeight.Light; "normal" -> FontWeight.Normal; "bold" -> FontWeight.Bold; else -> FontWeight.Medium }
fun txtAlign(k: String) = when (k) { "center" -> TextAlign.Center; "right" -> TextAlign.End; else -> TextAlign.Start }
fun txtColor(k: String): Color = when (k) {
    "accent" -> SoftB; "yellow" -> Color(0xFFFDE047); "cyan" -> Color(0xFF67E8F9)
    "green" -> Color(0xFF86EFAC); "pink" -> Color(0xFFF9A8D4); else -> Color.White
}

@Composable
fun Transcript(vm: MainVM, modifier: Modifier) {
    val s = vm.s
    val state = rememberLazyListState()
    val total = vm.lines.size + 1
    LaunchedEffect(total, vm.partial) { if (s.autoScroll) state.animateScrollToItem(total - 1) }
    val base = txtColor(s.textColor)
    val fam = fontFam(s.fontStyle); val wt = fontW(s.fontWeight); val al = txtAlign(s.textAlign)
    val lh = (s.textSize * s.lineSpacing).sp
    val body = if (s.highContrast || !s.fadeOld) 1f else 0.55f
    Box(
        modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent { drawContent(); drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black), 0f, 90f), blendMode = BlendMode.DstIn) }
    ) {
        if (vm.lines.isEmpty() && vm.partial.isEmpty())
            Text(if (vm.paused) "On hold.\nTap play to continue." else "Say something…", color = base.copy(0.4f), fontSize = (s.textSize + 4).sp,
                fontWeight = FontWeight.Light, fontFamily = fam, textAlign = al, lineHeight = lh,
                modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(bottom = 100.dp))
        LazyColumn(state = state, contentPadding = PaddingValues(top = 50.dp, bottom = 110.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            items(vm.lines.size) { i ->
                val newest = i == vm.lines.size - 1 && vm.partial.isEmpty()
                Text(vm.lines[i], color = base.copy(alpha = if (newest) 0.92f else body), fontSize = s.textSize.sp, lineHeight = lh,
                    fontWeight = wt, fontFamily = fam, letterSpacing = s.letterSpacing.sp, textAlign = al, modifier = Modifier.fillMaxWidth())
            }
            item {
                AnimatedVisibility(s.showPartial && vm.partial.isNotEmpty(), enter = fadeIn() + expandVertically()) {
                    Text(vm.partial, color = base, fontSize = s.textSize.sp, lineHeight = lh, fontWeight = FontWeight.SemiBold,
                        fontFamily = fam, letterSpacing = s.letterSpacing.sp, textAlign = al, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
fun HoldButton(paused: Boolean, animated: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val t = rememberInfiniteTransition(label = "hold")
    val ring by t.animateFloat(1f, 1.5f, infiniteRepeatable(tween(1500), RepeatMode.Restart), label = "ring")
    val ringA by t.animateFloat(0.45f, 0f, infiniteRepeatable(tween(1500), RepeatMode.Restart), label = "ringA")
    Box(modifier.size(104.dp), contentAlignment = Alignment.Center) {
        if (!paused && animated) Box(Modifier.size(74.dp).scale(ring).alpha(ringA).clip(CircleShape).background(AuroraBrush))
        Box(Modifier.size(74.dp).clip(CircleShape).background(if (paused) Brush.linearGradient(listOf(Magenta, Purple)) else AuroraBrush).clickable { onClick() }, contentAlignment = Alignment.Center) {
            if (paused) Icon(Icons.Default.PlayArrow, "Resume", tint = Color.White, modifier = Modifier.size(40.dp))
            else Canvas(Modifier.size(26.dp)) {
                val bw = size.width * 0.3f
                drawRoundRect(Color.White, Offset(size.width * 0.1f, 0f), Size(bw, size.height), CornerRadius(bw / 3))
                drawRoundRect(Color.White, Offset(size.width * 0.6f, 0f), Size(bw, size.height), CornerRadius(bw / 3))
            }
        }
    }
}

// ============ NAV ============
@Composable
fun NavBar(sel: Int, onSel: (Int) -> Unit) {
    val items = listOf("Live" to Icons.Default.Home, "Sounds" to Icons.Default.Notifications, "Search" to Icons.Default.Search, "History" to Icons.Default.DateRange, "Settings" to Icons.Default.Settings)
    Column(Modifier.background(Pal.t.bottom.copy(alpha = 0.93f))) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(GlassBorder))
        Row(Modifier.fillMaxWidth().height(64.dp)) {
            items.forEachIndexed { i, (name, icon) ->
                val on = i == sel
                Column(Modifier.weight(1f).fillMaxHeight().clickable { onSel(i) }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Box(Modifier.width(58.dp).height(30.dp).clip(RoundedCornerShape(50)).background(if (on) Purple.copy(0.4f) else Color.Transparent), contentAlignment = Alignment.Center) {
                        Icon(icon, name, tint = if (on) SoftB else Color.White.copy(0.5f), modifier = Modifier.size(22.dp))
                    }
                    Text(name, fontSize = 11.sp, color = if (on) Color.White else Color.White.copy(0.5f), fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal)
                }
            }
        }
    }
}

// ============ SOUNDS ============
@Composable
fun SoundsScreen(vm: MainVM) {
    val fmt = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
    Column(Modifier.fillMaxSize().padding(top = 18.dp)) {
        Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Sounds", fontSize = 32.sp, fontWeight = FontWeight.Light, modifier = Modifier.weight(1f))
            Chip("Clear log") { vm.soundLog.clear() }
        }
        Spacer(Modifier.height(8.dp))
        LabelRow(vm.labels)
        if (vm.soundLog.isEmpty()) Text("Detected sounds are logged here with the time.", color = Color.White.copy(0.45f), modifier = Modifier.padding(20.dp))
        LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(vm.soundLog.size) { i ->
                val e = vm.soundLog[i]
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Glass).border(1.dp, if (e.def.alert) Magenta.copy(0.6f) else GlassBorder, RoundedCornerShape(18.dp)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(e.def.emoji, fontSize = 24.sp); Spacer(Modifier.width(12.dp))
                    Text(e.def.name, fontSize = 16.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                    Text(fmt.format(Date(e.time)), fontSize = 12.sp, color = Color.White.copy(0.5f))
                }
            }
        }
    }
}

// ============ SEARCH ============
@Composable
fun SearchScreen(vm: MainVM) {
    var q by remember { mutableStateOf("") }
    val fmt = remember { SimpleDateFormat("MMM d · h:mm a", Locale.getDefault()) }
    val results = remember(q, vm.lines.size, vm.history.size) {
        val out = mutableListOf<Pair<String, String>>()
        if (q.isNotBlank()) {
            vm.lines.forEach { if (it.contains(q, true)) out += "Current session" to it }
            vm.history.forEach { ss -> ss.text.lines().forEach { if (it.contains(q, true)) out += fmt.format(Date(ss.time)) to it } }
        }
        out
    }
    Column(Modifier.fillMaxSize().padding(top = 18.dp)) {
        Text("Search", fontSize = 32.sp, fontWeight = FontWeight.Light, modifier = Modifier.padding(horizontal = 20.dp))
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            q, { q = it }, singleLine = true, shape = RoundedCornerShape(50),
            placeholder = { Text("Search everything you've transcribed") },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Magenta, unfocusedBorderColor = GlassBorder, focusedTextColor = Color.White,
                unfocusedTextColor = Color.White, cursorColor = Magenta, focusedContainerColor = Glass, unfocusedContainerColor = Glass
            )
        )
        if (q.isBlank()) Text("Type a word or phrase.", color = Color.White.copy(0.45f), modifier = Modifier.padding(20.dp))
        else if (results.isEmpty()) Text("No matches.", color = Color.White.copy(0.45f), modifier = Modifier.padding(20.dp))
        LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(results.size) { i ->
                GlassCard {
                    Text(results[i].first, fontSize = 12.sp, color = SoftA)
                    Spacer(Modifier.height(4.dp))
                    Text(results[i].second, fontSize = 15.sp)
                }
            }
        }
    }
}

// ============ HISTORY ============
@Composable
fun HistoryScreen(vm: MainVM, onShare: (String) -> Unit) {
    val fmt = remember { SimpleDateFormat("MMM d · h:mm a", Locale.getDefault()) }
    var open by remember { mutableLongStateOf(0L) }
    Column(Modifier.fillMaxSize().padding(top = 18.dp)) {
        Text("History", fontSize = 32.sp, fontWeight = FontWeight.Light, modifier = Modifier.padding(horizontal = 20.dp))
        if (vm.history.isEmpty()) Text("Sessions are saved here when you tap Clear or close the app.", color = Color.White.copy(0.45f), modifier = Modifier.padding(20.dp))
        LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(vm.history.size) { i ->
                val ss = vm.history[i]; val expanded = open == ss.time
                GlassCard {
                    Text(fmt.format(Date(ss.time)), fontSize = 12.sp, color = SoftA)
                    Spacer(Modifier.height(6.dp))
                    Text(ss.text, fontSize = 15.sp, maxLines = if (expanded) Int.MAX_VALUE else 3, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Chip(if (expanded) "Less" else "Read all") { open = if (expanded) 0L else ss.time }
                        Chip("Share") { onShare(ss.text) }
                        Chip("Delete") { vm.deleteSession(i) }
                    }
                }
            }
        }
    }
}

// ============ SETTINGS ============
@Composable
fun GroupHeader(title: String, count: String, open: Boolean, onClick: () -> Unit) = Row(
    Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(20.dp)).background(if (open) Purple.copy(0.28f) else Glass)
        .border(1.dp, if (open) Magenta.copy(0.6f) else GlassBorder, RoundedCornerShape(20.dp)).clickable { onClick() }.padding(18.dp),
    verticalAlignment = Alignment.CenterVertically
) {
    Column(Modifier.weight(1f)) { Text(title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold); Text(count, fontSize = 12.sp, color = Color.White.copy(0.5f)) }
    Text(if (open) "▾" else "▸", fontSize = 18.sp)
}

@Composable
fun ThemePicker(sel: Int, onPick: (Int) -> Unit) = GlassCard {
    Text("Theme  ·  ${THEMES[sel.coerceIn(THEMES.indices)].name}", fontSize = 14.sp)
    Spacer(Modifier.height(12.dp))
    THEMES.chunked(5).forEachIndexed { r, row ->
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            row.forEachIndexed { c, th ->
                val i = r * 5 + c
                Column(Modifier.width(54.dp).clickable { onPick(i) }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(46.dp).clip(CircleShape).background(Brush.linearGradient(listOf(th.c1, th.c2, th.c3)))
                        .border(if (i == sel) 3.dp else 1.dp, if (i == sel) Color.White else GlassBorder, CircleShape))
                    Text(th.name, fontSize = 9.sp, maxLines = 1, color = Color.White.copy(if (i == sel) 1f else 0.6f), modifier = Modifier.padding(top = 3.dp))
                }
            }
        }
    }
}

@Composable
fun SliderRow(title: String, v: Float, range: ClosedFloatingPointRange<Float>, fmt: (Float) -> String, onChange: (Float) -> Unit) = GlassCard {
    Row { Text(title, Modifier.weight(1f), fontSize = 14.sp); Text(fmt(v), fontSize = 14.sp, color = SoftB) }
    Slider(v, onChange, valueRange = range, colors = sliderColors())
}

@Composable
fun ActionRow(text: String, danger: Boolean = false, onClick: () -> Unit) = Box(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(if (danger) Color(0x33FF4D6D) else Glass)
        .border(1.dp, if (danger) Color(0x99FF4D6D) else GlassBorder, RoundedCornerShape(18.dp)).clickable { onClick() }.padding(16.dp)
) { Text(text, fontSize = 15.sp, fontWeight = FontWeight.Medium) }

@Composable
fun SettingsScreen(vm: MainVM) {
    val s = vm.s
    val open = remember { mutableStateListOf("Appearance") }
    var langMenu by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }
    fun LazyListScope.group(title: String, count: String, content: LazyListScope.() -> Unit) {
        item(key = "h_$title") { GroupHeader(title, count, title in open) { if (title in open) open.remove(title) else open.add(title) } }
        if (title in open) content()
    }
    if (confirmReset) AlertDialog(
        onDismissRequest = { confirmReset = false },
        confirmButton = { TextButton({ s.resetAll(); confirmReset = false }) { Text("Reset") } },
        dismissButton = { TextButton({ confirmReset = false }) { Text("Cancel") } },
        title = { Text("Reset all settings?") }, text = { Text("Every option goes back to its default. History is kept.") }
    )
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Column {
                Text("Settings", fontSize = 32.sp, fontWeight = FontWeight.Light)
                Text("48 options + 90 sound labels + 25 themes. Tap a group to open it.", fontSize = 13.sp, color = Color.White.copy(0.5f))
            }
        }
        group("Appearance", "13 options · 25 themes") {
            item { ThemePicker(Pal.index) { s.pickTheme(it) } }
            item { OptionRow("Background", listOf("particles" to "Particles", "grid" to "Grid", "mesh" to "Mesh", "midnight" to "Midnight", "plain" to "Plain"), s.bg) { s.bg = it } }
            item { OptionRow("Wave style", listOf("flow" to "Flow", "bars" to "Bars", "dots" to "Dots"), s.waveStyle) { s.waveStyle = it } }
            item { OptionRow("Wave position", listOf("top" to "Top", "bottom" to "Bottom"), if (s.waveTop) "top" else "bottom") { s.waveTop = it == "top" } }
            item { SliderRow("Wave height", s.waveHeight, 0.5f..1.6f, { "%.1fx".format(it) }) { s.waveHeight = it } }
            item { SliderRow("Wave speed", s.waveSpeed, 0.3f..2.5f, { "%.1fx".format(it) }) { s.waveSpeed = it } }
            item { SliderRow("Mic sensitivity (wave)", s.micGain, 0.5f..3f, { "%.1fx".format(it) }) { s.micGain = it } }
            item { SliderRow("Background dimming", s.bgDim, 0f..0.7f, { "${(it * 100).toInt()}%" }) { s.bgDim = it } }
            item { SliderRow("Particle amount", s.particles, 8f..48f, { "${it.toInt()}" }) { s.particles = it } }
            item { SwitchRow("Animations", s.animations) { s.animations = it } }
            item { SwitchRow("Keep screen on", s.keepOn) { s.keepOn = it } }
            item { SwitchRow("Haptic feedback", s.haptics) { s.haptics = it } }
            item { SwitchRow("Start on hold", s.startPaused) { s.startPaused = it } }
        }
        group("Text", "14 options") {
            item {
                GlassCard {
                    Text("Preview", fontSize = 12.sp, color = Color.White.copy(0.5f))
                    Text("The quick brown fox jumps over the lazy dog", fontSize = s.textSize.sp, lineHeight = (s.textSize * s.lineSpacing).sp,
                        color = txtColor(s.textColor), fontFamily = fontFam(s.fontStyle), fontWeight = fontW(s.fontWeight),
                        letterSpacing = s.letterSpacing.sp, textAlign = txtAlign(s.textAlign), modifier = Modifier.fillMaxWidth())
                }
            }
            item { SliderRow("Text size", s.textSize, 14f..72f, { "${it.toInt()}" }) { s.textSize = it } }
            item { OptionRow("Font", listOf("sans" to "Sans", "serif" to "Serif", "mono" to "Mono", "cursive" to "Script"), s.fontStyle) { s.fontStyle = it } }
            item { OptionRow("Weight", listOf("light" to "Light", "normal" to "Normal", "medium" to "Medium", "bold" to "Bold"), s.fontWeight) { s.fontWeight = it } }
            item { SliderRow("Line spacing", s.lineSpacing, 1f..2f, { "%.2f".format(it) }) { s.lineSpacing = it } }
            item { SliderRow("Letter spacing", s.letterSpacing, 0f..3f, { "%.1f".format(it) }) { s.letterSpacing = it } }
            item { OptionRow("Alignment", listOf("left" to "Left", "center" to "Center", "right" to "Right"), s.textAlign) { s.textAlign = it } }
            item { OptionRow("Text color", listOf("white" to "White", "accent" to "Theme", "yellow" to "Yellow", "cyan" to "Cyan", "green" to "Green", "pink" to "Pink"), s.textColor) { s.textColor = it } }
            item { SwitchRow("High-contrast text", s.highContrast) { s.highContrast = it } }
            item { SwitchRow("Show live words as you speak", s.showPartial) { s.showPartial = it } }
            item { SwitchRow("Auto-scroll", s.autoScroll) { s.autoScroll = it } }
            item { SwitchRow("Timestamps", s.timestamps) { s.timestamps = it } }
            item { SwitchRow("Fade older lines", s.fadeOld) { s.fadeOld = it } }
            item { SwitchRow("Auto-capitalize sentences", s.autoCap) { s.autoCap = it } }
            item { SwitchRow("Add period at end", s.addPeriod) { s.addPeriod = it } }
        }
        group("Language & speech", "3 options · 21 languages") {
            item {
                Box {
                    GlassCard(Modifier.clickable { langMenu = true }) {
                        Text(LANGUAGES.firstOrNull { it.first == s.lang }?.second ?: s.lang, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                        Text("Tap to change", fontSize = 12.sp, color = Color.White.copy(0.5f))
                    }
                    DropdownMenu(langMenu, { langMenu = false }) {
                        LANGUAGES.forEach { (code, name) -> DropdownMenuItem(text = { Text(name) }, onClick = { vm.setLang(code); langMenu = false }) }
                    }
                }
            }
            item { SwitchRow("Mask offensive words", s.maskProfanity) { s.maskProfanity = it } }
            item { SwitchRow("Prefer offline recognition", s.preferOffline) { s.preferOffline = it } }
        }
        group("Bluetooth voice", "5 options") {
            item { SwitchRow("Speak to Bluetooth only", s.speakBt) { s.speakBt = it } }
            item { OptionRow("Speak", listOf("words" to "Every word", "sentences" to "Full sentences"), s.btMode) { s.btMode = it } }
            item { SliderRow("Voice speed", s.btRate, 0.5f..2f, { "%.1fx".format(it) }) { s.btRate = it } }
            item { SliderRow("Voice pitch", s.btPitch, 0.5f..2f, { "%.1fx".format(it) }) { s.btPitch = it } }
            item { SliderRow("Volume", s.btVolume, 0f..1f, { "${(it * 100).toInt()}%" }) { s.btVolume = it } }
        }
        group("Sound detection", "9 options") {
            item { SwitchRow("Detect sounds", s.soundOn) { s.soundOn = it; vm.applySound() } }
            item { SwitchRow("Only important sounds (alarms, sirens…)", s.onlyAlerts) { s.onlyAlerts = it } }
            item { SwitchRow("Vibrate on important sounds", s.vibrate) { s.vibrate = it } }
            item { OptionRow("Vibration length", listOf("100" to "Short", "250" to "Medium", "500" to "Long"), s.vibLen.toString()) { s.vibLen = it.toInt() } }
            item { SwitchRow("Flash screen on important sounds", s.alertFlash) { s.alertFlash = it } }
            item { SliderRow("Sensitivity", s.threshold, 0.15f..0.8f, { "${(it * 100).toInt()}%" }) { s.threshold = it; vm.applySound() } }
            item { SliderRow("Chips shown at once", s.chips, 1f..6f, { "${it.toInt()}" }) { s.chips = it } }
            item { SliderRow("Chip stays on screen", s.linger, 0.5f..6f, { "%.1fs".format(it) }) { s.linger = it } }
            item { SliderRow("Log repeat gap", s.logGap, 1f..20f, { "${it.toInt()}s" }) { s.logGap = it } }
        }
        group("Sound labels", "90 switches") {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button({ s.setAllLabels(true) }, colors = ButtonDefaults.buttonColors(containerColor = Blue)) { Text("Enable all") }
                    Button({ s.setAllLabels(false) }, colors = ButtonDefaults.buttonColors(containerColor = Magenta)) { Text("Disable all") }
                }
            }
            items(Labels.all.size) { i ->
                val l = Labels.all[i]
                SwitchRow("${l.emoji}  ${l.name}", l.key !in s.disabled) { s.setLabel(l.key, it) }
            }
        }
        group("Data", "4 options") {
            item { SwitchRow("Auto-save sessions when cleared", s.autoSave) { s.autoSave = it } }
            item { ActionRow("Clear history") { vm.clearHistory() } }
            item { ActionRow("Clear sound log") { vm.soundLog.clear() } }
            item { ActionRow("Reset all settings", danger = true) { confirmReset = true } }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
fun OptionRow(title: String, options: List<Pair<String, String>>, current: String, onPick: (String) -> Unit) = GlassCard {
    Text(title, fontSize = 14.sp); Spacer(Modifier.height(10.dp))
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (k, n) ->
            val sel = k == current
            Box(
                Modifier.clip(RoundedCornerShape(50)).then(if (sel) Modifier.background(AuroraBrush) else Modifier.background(Glass))
                    .clickable { onPick(k) }.padding(horizontal = 16.dp, vertical = 9.dp)
            ) { Text(n, fontSize = 14.sp, fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal) }
        }
    }
}

@Composable
fun sliderColors() = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Magenta, inactiveTrackColor = Color(0x33FFFFFF))

@Composable
fun GlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) = Column(
    modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Glass).border(1.dp, GlassBorder, RoundedCornerShape(20.dp)).padding(16.dp), content = content
)

@Composable
fun Section(t: String) = Text(t.uppercase(), fontSize = 12.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.SemiBold, color = SoftA, modifier = Modifier.padding(top = 16.dp, start = 4.dp))

@Composable
fun SwitchRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit) = Row(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Glass).border(1.dp, GlassBorder, RoundedCornerShape(18.dp)).padding(horizontal = 16.dp, vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically
) {
    Text(title, Modifier.weight(1f), fontSize = 15.sp)
    Switch(checked, onChange, colors = SwitchDefaults.colors(checkedTrackColor = Magenta, checkedThumbColor = Color.White, uncheckedTrackColor = Color(0x33FFFFFF), uncheckedThumbColor = Color(0xAAFFFFFF), uncheckedBorderColor = Color.Transparent))
}
