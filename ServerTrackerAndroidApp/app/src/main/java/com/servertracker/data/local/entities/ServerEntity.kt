package com.servertracker.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "servers")
data class ServerEntity(
    @PrimaryKey val id: String,
    val name: String,
    val host: String,
    val port: Int,
    val useTls: Boolean = false,
    val tlsFingerprint: String? = null,
    val accessToken: String = "",
    val refreshToken: String = ""
)
