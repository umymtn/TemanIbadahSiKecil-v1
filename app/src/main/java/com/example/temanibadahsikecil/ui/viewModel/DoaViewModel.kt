package com.example.temanibadahsikecil.ui.viewModel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.viewModelScope
import com.example.temanibadahsikecil.data.database.DoaDatabase
import com.example.temanibadahsikecil.data.model.DoaModel
import com.example.temanibadahsikecil.repository.DoaRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class DoaViewModel(application: Application): AndroidViewModel(application) {

    private val repository: DoaRepository

    val allDoas: LiveData<List<DoaModel>>

    init {
        val dao = DoaDatabase.getDatabase(application).doaDao()
        repository = DoaRepository(dao)
        allDoas = repository.allDoas
    }

    fun insertDoa(doa: DoaModel) = viewModelScope.launch(Dispatchers.IO){
        repository.insertDoa(doa)
    }

    fun deleteDoa(doa: DoaModel) = viewModelScope.launch(Dispatchers.IO){
        repository.deleteDoa(doa)
    }
}