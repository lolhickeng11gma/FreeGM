package com.freegm.engine

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

private val PALETTE = listOf<Long>(0xFF4CAF50, 0xFFF44336, 0xFF2196F3, 0xFFFFC107, 0xFF9C27B0, 0xFFFFFFFF)
private val EVENTS = listOf(
    "create" to "Create (при создании)",
    "step" to "Step (каждый кадр)",
    "touch" to "Touch (пока касаетесь экрана)"
)

@Composable
fun ProjectList(onOpen: (Project) -> Unit) {
    val ctx = LocalContext.current
    val names = remember { Storage.list(ctx) }
    var newName by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("FreeGM — проекты", style = MaterialTheme.typography.headlineSmall)
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                newName, { newName = it }, Modifier.weight(1f),
                label = { Text("Название нового проекта") }, singleLine = true
            )
            Spacer(Modifier.width(8.dp))
            Button({ if (newName.isNotBlank()) onOpen(Storage.create(ctx, newName)) }) { Text("Создать") }
        }
        LazyColumn {
            items(names) { n -> TextButton({ onOpen(Storage.load(ctx, n)) }) { Text(n) } }
        }
    }
}

@Composable
fun Editor(project: Project, onClose: () -> Unit) {
    val ctx = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var tick by remember { mutableIntStateOf(0) }
    val changed = { Storage.save(ctx, project); tick++ }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClose) { Text("← Закрыть") }
            Text(project.name, style = MaterialTheme.typography.titleMedium)
        }
        TabRow(selectedTabIndex = tab) {
            listOf("Объекты", "Комнаты", "Играть").forEachIndexed { i, t ->
                Tab(tab == i, { tab = i }) { Text(t, Modifier.padding(12.dp)) }
            }
        }
        when (tab) {
            0 -> ObjectsTab(project, tick, changed)
            1 -> RoomsTab(project, tick, changed)
            else -> PlayTab(project)
        }
    }
}

@Composable
fun ObjectsTab(p: Project, tick: Int, changed: () -> Unit) {
    var sel by remember { mutableIntStateOf(-1) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button({
            p.objects.add(GameObject("obj_${p.objects.size + 1}"))
            sel = p.objects.size - 1
            changed()
        }) { Text("+ Объект") }
        p.objects.forEachIndexed { i, o ->
            OutlinedButton({ sel = i }, Modifier.fillMaxWidth()) { Text((if (i == sel) "● " else "") + o.name) }
        }
        val o = p.objects.getOrNull(sel)
        if (o != null) {
            val id = System.identityHashCode(o)
            Text("Цвет")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PALETTE.forEach { c ->
                    Box(
                        Modifier.size(36.dp).background(Color(c))
                            .border(if (o.color == c) 3.dp else 0.dp, Color.Gray)
                            .clickable { o.color = c; changed() }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                var ws by remember(id) { mutableStateOf(o.w.toInt().toString()) }
                var hs by remember(id) { mutableStateOf(o.h.toInt().toString()) }
                OutlinedTextField(
                    ws, { ws = it; it.toFloatOrNull()?.let { v -> o.w = v; changed() } },
                    Modifier.weight(1f), label = { Text("Ширина") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(
                    hs, { hs = it; it.toFloatOrNull()?.let { v -> o.h = v; changed() } },
                    Modifier.weight(1f), label = { Text("Высота") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
            EVENTS.forEach { (k, label) ->
                var t by remember(id, k) { mutableStateOf(o.events[k] ?: "") }
                OutlinedTextField(
                    t, { t = it; o.events[k] = it; changed() }, Modifier.fillMaxWidth(),
                    label = { Text(label) }, minLines = 3,
                    textStyle = TextStyle(fontFamily = FontFamily.Monospace)
                )
            }
            Button({
                p.objects.remove(o)
                p.rooms.forEach { r -> r.instances.removeAll { it.objectName == o.name } }
                sel = -1
                changed()
            }) { Text("Удалить объект") }
        }
    }
}

@Composable
fun RoomsTab(p: Project, tick: Int, changed: () -> Unit) {
    var sel by remember { mutableIntStateOf(0) }
    var brush by remember { mutableIntStateOf(0) } // -1 = ластик
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button({
                p.rooms.add(Room("room${p.rooms.size + 1}"))
                sel = p.rooms.size - 1
                changed()
            }) { Text("+ Комната") }
            p.rooms.forEachIndexed { i, r ->
                OutlinedButton({ sel = i }) { Text((if (i == sel) "● " else "") + r.name) }
            }
        }
        val room = p.rooms.getOrNull(sel)
        if (room == null) {
            Text("Нет комнат")
        } else {
            Text("Кисть:")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton({ brush = -1 }) { Text((if (brush == -1) "● " else "") + "Ластик") }
                p.objects.forEachIndexed { i, o ->
                    OutlinedButton({ brush = i }) { Text((if (i == brush) "● " else "") + o.name) }
                }
            }
            Canvas(
                Modifier.height(420.dp).aspectRatio(room.width.toFloat() / room.height)
                    .pointerInput(sel, brush) {
                        detectTapGestures { off ->
                            val sc = room.width / size.width.toFloat()
                            val px = off.x * sc
                            val py = off.y * sc
                            if (brush == -1) {
                                val hit = room.instances.lastOrNull { ins ->
                                    val o = p.objects.find { it.name == ins.objectName }
                                    o != null && px >= ins.x && px <= ins.x + o.w && py >= ins.y && py <= ins.y + o.h
                                }
                                if (hit != null) { room.instances.remove(hit); changed() }
                            } else {
                                val o = p.objects.getOrNull(brush) ?: return@detectTapGestures
                                room.instances.add(Instance(o.name, px - o.w / 2, py - o.h / 2))
                                changed()
                            }
                        }
                    }
            ) {
                @Suppress("UNUSED_VARIABLE") val redraw = tick
                val sc = room.width / size.width
                drawRect(Color(room.bg))
                room.instances.forEach { ins ->
                    val o = p.objects.find { it.name == ins.objectName }
                    if (o != null) drawRect(Color(o.color), Offset(ins.x / sc, ins.y / sc), Size(o.w / sc, o.h / sc))
                }
            }
            Button({ room.instances.clear(); changed() }) { Text("Очистить комнату") }
        }
    }
}

@Composable
fun PlayTab(p: Project) {
    var run by remember { mutableIntStateOf(0) }
    var roomIdx by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.padding(8.dp).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button({ run++ }) { Text("Перезапуск") }
            p.rooms.forEachIndexed { i, r -> TextButton({ roomIdx = i; run++ }) { Text(r.name) } }
        }
        key(run) {
            AndroidView(
                factory = { ctx -> GameView(ctx, GameEngine(p, roomIdx)) },
                modifier = Modifier.fillMaxWidth().weight(1f)
            )
        }
    }
}
