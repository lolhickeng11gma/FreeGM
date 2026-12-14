package com.freegm.engine

import org.luaj.vm2.Globals
import org.luaj.vm2.LuaError
import org.luaj.vm2.LuaTable
import org.luaj.vm2.LuaValue
import org.luaj.vm2.lib.ThreeArgFunction
import org.luaj.vm2.lib.ZeroArgFunction
import org.luaj.vm2.lib.jse.JsePlatform

class Inst(val obj: GameObject, var x: Float, var y: Float) {
    var dead = false
    val self = LuaTable()
}

class GameEngine(val project: Project, roomIndex: Int = 0) {
    val room: Room = project.rooms.getOrElse(roomIndex) { Room("empty") }
    val instances = ArrayList<Inst>()
    var touching = false
    var touchX = 0f
    var touchY = 0f
    var lastError: String? = null

    private val globals: Globals = JsePlatform.standardGlobals()
    private val pending = ArrayList<Inst>()
    private val cache = HashMap<String, LuaValue>()
    private var current: Inst? = null

    init {
        globals.set("room_width", LuaValue.valueOf(room.width))
        globals.set("room_height", LuaValue.valueOf(room.height))
        globals.set("instance_destroy", object : ZeroArgFunction() {
            override fun call(): LuaValue {
                current?.dead = true
                return LuaValue.NIL
            }
        })
        globals.set("instance_create", object : ThreeArgFunction() {
            override fun call(a: LuaValue, b: LuaValue, c: LuaValue): LuaValue {
                spawn(a.tojstring(), b.tofloat(), c.tofloat())
                return LuaValue.NIL
            }
        })
        for (i in room.instances) spawn(i.objectName, i.x, i.y)
        flush()
    }

    private fun spawn(name: String, x: Float, y: Float) {
        val o = project.objects.find { it.name == name } ?: return
        pending.add(Inst(o, x, y))
    }

    private fun flush() {
        while (pending.isNotEmpty()) {
            val batch = ArrayList(pending)
            pending.clear()
            for (i in batch) {
                instances.add(i)
                run(i, "create")
            }
        }
    }

    private fun run(i: Inst, ev: String) {
        val code = i.obj.events[ev]
        if (code.isNullOrBlank()) return
        val key = i.obj.name + ":" + ev
        try {
            val chunk = cache.getOrPut(key) { globals.load(code, key) }
            current = i
            globals.set("self", i.self)
            globals.set("x", LuaValue.valueOf(i.x.toDouble()))
            globals.set("y", LuaValue.valueOf(i.y.toDouble()))
            globals.set("touch_x", LuaValue.valueOf(touchX.toDouble()))
            globals.set("touch_y", LuaValue.valueOf(touchY.toDouble()))
            chunk.call()
            i.x = globals.get("x").tofloat()
            i.y = globals.get("y").tofloat()
            lastError = null
        } catch (e: LuaError) {
            lastError = "$key: ${e.message}"
        }
    }

    fun update() {
        for (i in ArrayList(instances)) {
            if (i.dead) continue
            run(i, "step")
            if (touching) run(i, "touch")
        }
        instances.removeAll { it.dead }
        flush()
    }
}
