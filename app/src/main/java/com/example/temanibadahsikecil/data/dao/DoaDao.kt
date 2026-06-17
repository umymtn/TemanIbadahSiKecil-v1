package com.example.temanibadahsikecil.data.dao

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.*
import com.example.temanibadahsikecil.data.model.DoaModel

@Dao
interface DoaDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDoa(doa: DoaModel)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertAll(doas: List<DoaModel>)

    @Query("SELECT * FROM DoaModel ORDER BY id ASC")
    fun getAllDoa(): LiveData<List<DoaModel>>

    @Delete
    suspend fun deleteDoa(doa: DoaModel)

}