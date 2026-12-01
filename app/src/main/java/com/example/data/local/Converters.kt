package com.example.data.local

import androidx.room.TypeConverter
import org.json.JSONArray
import org.json.JSONObject

class SpendPulseConverters {

    @TypeConverter
    fun fromNecessityLevel(value: NecessityLevel): String = value.name

    @TypeConverter
    fun toNecessityLevel(value: String): NecessityLevel =
        runCatching { NecessityLevel.valueOf(value) }.getOrDefault(NecessityLevel.USEFUL)

    @TypeConverter
    fun fromCustomFieldType(value: CustomFieldType): String = value.name

    @TypeConverter
    fun toCustomFieldType(value: String): CustomFieldType =
        runCatching { CustomFieldType.valueOf(value) }.getOrDefault(CustomFieldType.TEXT)

    @TypeConverter
    fun fromStringList(list: List<String>): String {
        val array = JSONArray()
        list.forEach { array.put(it) }
        return array.toString()
    }

    @TypeConverter
    fun toStringList(json: String?): List<String> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(json)
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val item = array.optString(i)
                    if (item.isNotBlank()) add(item)
                }
            }
        }.getOrDefault(emptyList())
    }

    @TypeConverter
    fun fromStringMap(map: Map<String, String>): String {
        val obj = JSONObject()
        map.forEach { (key, value) -> obj.put(key, value) }
        return obj.toString()
    }

    @TypeConverter
    fun toStringMap(json: String?): Map<String, String> {
        if (json.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(json)
            val result = LinkedHashMap<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                result[key] = obj.optString(key, "")
            }
            result
        }.getOrDefault(emptyMap())
    }
}
