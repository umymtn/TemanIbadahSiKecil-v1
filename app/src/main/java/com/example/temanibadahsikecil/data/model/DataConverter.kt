package com.example.temanibadahsikecil.data.model

import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class DataConverter {
    @TypeConverter
    fun fromCheckpointList(value: List<CheckpointModel>?): String {
        val gson = Gson()
        val type = object : TypeToken<List<CheckpointModel>>() {}.type
        return gson.toJson(value, type)
    }

    @TypeConverter
    fun toCheckpointList(value: String): List<CheckpointModel> {
        val gson = Gson()
        val type = object : TypeToken<List<CheckpointModel>>() {}.type
        return gson.fromJson(value, type)
    }
}