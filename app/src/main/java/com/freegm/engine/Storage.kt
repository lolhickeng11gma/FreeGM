package com.freegm.engine

import android.content.Context
import org.json.JSONObject
import java.io.File

object Storage {
    private fun root(ctx: Context) = File(ctx.filesDir, "projects").apply { mkdirs() }

    fun list(ctx: Context): List<String> =
        root(ctx).listFiles()?.filter { it.isDirectory }?.map { it.name }?.sorted() ?: emptyList()

    fun save(ctx: Context, p: Project) {
        val d = File(root(ctx), p.name).apply { mkdirs() }
        File(d, "project.json").writeText(p.toJson().toString(2))
    }

    fun load(ctx: Context, name: String): Project =
        Project.fromJson(JSONObject(File(File(root(ctx), name), "project.json").readText()))

    fun create(ctx: Context, rawName: String): Project {
        val name = rawName.trim().replace(Regex("[^A-Za-z0-9_-]"), "_").ifEmpty { "game" }
        if (File(File(root(ctx), name), "project.json").exists()) return load(ctx, name)
        val p = Project(name)
        p.objects.add(
            GameObject(
                "obj_ball", 0xFF2196F3, 32f, 32f,
                mutableMapOf(
                    "create" to "self.vx = 3\nself.vy = 2",
                    "step" to "x = x + self.vx\ny = y + self.vy\n" +
                        "if x < 0 or x > room_width - 32 then self.vx = -self.vx end\n" +
                        "if y < 0 or y > room_height - 32 then self.vy = -self.vy end",
                    "touch" to "x = touch_x - 16\ny = touch_y - 16"
                )
            )
        )
        p.rooms.add(Room("room1", instances = mutableListOf(Instance("obj_ball", 100f, 100f))))
        save(ctx, p)
        return p
    }
}
