package com.example.temanibadahsikecil.repository

import androidx.lifecycle.LiveData
import com.example.temanibadahsikecil.data.dao.DoaDao
import com.example.temanibadahsikecil.data.model.DoaModel

class DoaRepository(private val dao: DoaDao) {

    val allDoas: LiveData<List<DoaModel>> = dao.getAllDoa()

    suspend fun insertDoa(doa: DoaModel) {
        dao.insertDoa(doa)
    }

    suspend fun deleteDoa(doa: DoaModel) {
        dao.deleteDoa(doa)
    }
}