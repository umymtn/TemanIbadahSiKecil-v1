package com.example.temanibadahsikecil.data.model

import android.os.Parcelable
import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.parcelize.Parcelize

@Parcelize
@Entity(tableName = "DoaModel")
data class DoaModel(
    @PrimaryKey(autoGenerate = false)
    val id : String,
    val imgSource: String,
    val title: String,
    val arabicText: String,
    val indoText: String,
    val translate: String,
    val audioSource: String,
    val checkpoints: List<CheckpointModel>
): Parcelable

@Parcelize
data class CheckpointModel(
    val index: Int,
    val huruf: String,
    val tipe: String,     // "MAKHRAJ" atau "MAD"
    val feedback: String
): Parcelable