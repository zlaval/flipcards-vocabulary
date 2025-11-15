package com.ezla.vocabulary.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.ezla.vocabulary.data.IdProvider

@Entity(
    tableName = "settings",
)
data class SettingsEntity(

    @PrimaryKey
    val id: String = IdProvider.newId(),

    @ColumnInfo("language")
    val language: String

)