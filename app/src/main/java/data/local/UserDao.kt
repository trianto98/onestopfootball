package com.example.onestopfootball.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface UserDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertUser(user: UserEntity): Long

    @Query(
        """
        SELECT * FROM users
        WHERE username_key = :usernameKey
        LIMIT 1
        """
    )
    suspend fun findByUsername(usernameKey: String): UserEntity?

    @Query(
        """
        SELECT * FROM users
        WHERE email_key = :emailKey
        LIMIT 1
        """
    )
    suspend fun findByEmail(emailKey: String): UserEntity?

    @Query(
        """
        SELECT * FROM users
        WHERE id = :userId
        LIMIT 1
        """
    )
    suspend fun findById(userId: Int): UserEntity?

    @Query(
        """
        SELECT * FROM users
        WHERE is_active = 1
        LIMIT 1
        """
    )
    suspend fun getActiveUser(): UserEntity?

    @Query("UPDATE users SET is_active = 0")
    suspend fun clearActiveUsers()

    // A single SQL statement ensures there is only one active local session.
    @Query(
        """
        UPDATE users
        SET is_active = CASE WHEN id = :userId THEN 1 ELSE 0 END
        """
    )
    suspend fun setActiveUser(userId: Int)

    @Query(
        """
        UPDATE users SET
            avatar_id = :avatarId,
            favorite_team_id = :teamId,
            favorite_team_name = :teamName,
            favorite_team_logo = :teamLogo,
            favorite_league_id = :leagueId,
            favorite_league_name = :leagueName
        WHERE id = :userId
        """
    )
    suspend fun updateFavoriteSetup(
        userId: Int,
        avatarId: String,
        teamId: Int,
        teamName: String,
        teamLogo: String,
        leagueId: Int,
        leagueName: String
    ): Int
}