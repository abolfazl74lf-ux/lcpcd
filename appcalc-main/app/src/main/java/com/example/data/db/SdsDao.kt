package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SdsDao {
    @Query("SELECT * FROM offline_sds ORDER BY dateAddedTimestamp DESC")
    fun getAllOfflineSds(): Flow<List<OfflineSdsEntity>>

    @Query("SELECT * FROM offline_sds WHERE chemicalName LIKE '%' || :query || '%' OR casNumber LIKE '%' || :query || '%' OR molecularFormula LIKE '%' || :query || '%' OR customTags LIKE '%' || :query || '%' ORDER BY dateAddedTimestamp DESC")
    fun searchOfflineSds(query: String): Flow<List<OfflineSdsEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSds(sds: OfflineSdsEntity): Long

    @Delete
    suspend fun deleteSds(sds: OfflineSdsEntity)
}
