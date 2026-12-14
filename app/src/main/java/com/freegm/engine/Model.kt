package com.freegm.engine

import org.json.JSONArray
import org.json.JSONObject

data class GameObject(
    var name: String,
    var color: Long = 0xFF4CAF50,
    var w: Float = 32f,
    var h: Float = 32f,
    val events: MutableMap<String, String> = mutableMapOf()
)

data class Instance(var objectName: String, var x: Float, var y: Float)

data class Room(
    var name: String,
    var width: Int = 480,
    var height: Int = 800,
    var bg: Long = 0xFF202020,
    val instances: MutableList<Instance> = mutableListOf()
)

data class Project(
    var name: String,
    val objects: MutableList<GameObject> = mutableListOf(),
    val rooms: MutableList<Room> = mutableListOf()
) {
    fun toJson(): JSONObject {
        val objs = JSONArray()
        for (o in objects) {
            objs.put(
                JSONObject()
                    .put("name", o.name).put("color", o.color)
                    .put("w", o.w.toDouble()).put("h", o.h.toDouble())
                    .put("events", JSONObject(o.events as Map<*, *>))
            )
        }
        val rms = JSONArray()
        for (r in rooms) {
            val ins = JSONArray()
            for (i in r.instances) {
                ins.put(
                    JSONObject().put("o", i.objectName)
                        .put("x", i.x.toDouble()).put("y", i.y.toDouble())
                )
            }
            rms.put(
                JSONObject().put("name", r.name).put("width", r.width)
                    .put("height", r.height).put("bg", r.bg).put("instances", ins)
            )
        }
        return JSONObject().put("name", name).put("objects", objs).put("rooms", rms)
    }

    companion object {
        fun fromJson(j: JSONObject): Project {
            val p = Project(j.getString("name"))
            val oa = j.getJSONArray("objects")
            for (n in 0 until oa.length()) {
                val o = oa.getJSONObject(n)
                val ev = mutableMapOf<String, String>()
                val eo = o.getJSONObject("events")
                for (k in eo.keys()) ev[k] = eo.getString(k)
                p.objects.add(
                    GameObject(
                        o.getString("name"), o.getLong("color"),
                        o.getDouble("w").toFloat(), o.getDouble("h").toFloat(), ev
                    )
                )
            }
            val ra = j.getJSONArray("rooms")
            for (n in 0 until ra.length()) {
                val r = ra.getJSONObject(n)
                val room = Room(
                    r.getString("name"), r.getInt("width"),
                    r.getInt("height"), r.getLong("bg")
                )
                val ia = r.getJSONArray("instances")
                for (m in 0 until ia.length()) {
                    val i = ia.getJSONObject(m)
                    room.instances.add(
                        Instance(i.getString("o"), i.getDouble("x").toFloat(), i.getDouble("y").toFloat())
                    )
                }
                p.rooms.add(room)
            }
            return p
        }
    }
}
