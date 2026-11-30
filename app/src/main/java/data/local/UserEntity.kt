package com.example.onestopfootball.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "users",
    indices = [
        Index(value = ["username_key"], unique = true),
        Index(value = ["email_key"], unique = true)
    ]
)
data class UserEntity(

    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val username: String,

    @ColumnInfo(name = "username_key")
    val usernameKey: String,

    val email: String,

    @ColumnInfo(name = "email_key")
    val emailKey: String,

    @ColumnInfo(name = "password_hash")
    val passwordHash: String,

    @ColumnInfo(name = "password_salt")
    val passwordSalt: String,

    @ColumnInfo(name = "password_algorithm")
    val passwordAlgorithm: String,

    @ColumnInfo(name = "password_iterations")
    val passwordIterations: Int,

    @ColumnInfo(name = "avatar_id", defaultValue = "NULL")
    val avatarId: String? = null,

    @ColumnInfo(name = "favorite_team_id", defaultValue = "NULL")
    val favoriteTeamId: Int? = null,

    @ColumnInfo(name = "favorite_team_name", defaultValue = "NULL")
    val favoriteTeamName: String? = null,

    @ColumnInfo(name = "favorite_team_logo", defaultValue = "NULL")
    val favoriteTeamLogo: String? = null,

    @ColumnInfo(name = "favorite_league_id", defaultValue = "NULL")
    val favoriteLeagueId: Int? = null,

    @ColumnInfo(name = "favorite_league_name", defaultValue = "NULL")
    val favoriteLeagueName: String? = null,

    @ColumnInfo(name = "is_active", defaultValue = "0")
    val isActive: Boolean = false,

    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
)