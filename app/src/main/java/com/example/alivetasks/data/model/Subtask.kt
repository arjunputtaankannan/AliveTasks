package com.example.alivetasks.data.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class Subtask(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val isDone: Boolean = false
)

object SubtaskHelper {

    fun parseJson(json: String?): List<Subtask> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(json)
            val list = mutableListOf<Subtask>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(
                    Subtask(
                        id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                        title = obj.getString("title"),
                        isDone = obj.optBoolean("isDone", false)
                    )
                )
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun toJson(subtasks: List<Subtask>): String {
        if (subtasks.isEmpty()) return ""
        val array = JSONArray()
        subtasks.forEach {
            val obj = JSONObject().apply {
                put("id", it.id)
                put("title", it.title)
                put("isDone", it.isDone)
            }
            array.put(obj)
        }
        return array.toString()
    }
}
