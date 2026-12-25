package com.projectdetox.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface OverrideRequestDao {

    @Query("SELECT * FROM override_request ORDER BY created_at DESC")
    fun observeHistory(): Flow<List<OverrideRequestEntity>>

    @Insert
    suspend fun insert(entity: OverrideRequestEntity)
}
