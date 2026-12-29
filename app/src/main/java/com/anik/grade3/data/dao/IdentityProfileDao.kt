package com.anik.grade3.data.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.anik.grade3.data.entity.IdentityProfileEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface IdentityProfileDao {
    @Query("SELECT * FROM identity_profile WHERE id = 1 LIMIT 1")
    fun observeProfile(): Flow<IdentityProfileEntity?>

    @Query("SELECT * FROM identity_profile WHERE id = 1 LIMIT 1")
    suspend fun getProfile(): IdentityProfileEntity?

    @Upsert
    suspend fun upsertProfile(profile: IdentityProfileEntity)
}
