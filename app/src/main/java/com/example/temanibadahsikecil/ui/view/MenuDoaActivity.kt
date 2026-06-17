package com.example.temanibadahsikecil.ui.view


import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.temanibadahsikecil.databinding.MenuDoaBinding
import com.example.temanibadahsikecil.ui.adapter.DoaAdapter
import com.example.temanibadahsikecil.ui.viewModel.DoaViewModel

class MenuDoaActivity : AppCompatActivity() {

    private lateinit var binding: MenuDoaBinding
    private lateinit var doaViewModel: DoaViewModel
    private lateinit var adapter: DoaAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = MenuDoaBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener{
            val intent = Intent(this, MenuActivity::class.java)
            startActivity(intent)
        }

        setupRecyclerView()
        setupViewModel()
    }

    private fun setupRecyclerView() {
        adapter = DoaAdapter { selectedDoa ->
            val intent = Intent(this, SelectedDoaActivity::class.java)

            intent.putExtra("EXTRA_DOA", selectedDoa)
            Toast.makeText(this, "Kamu memilih: ${selectedDoa.title}", Toast.LENGTH_SHORT).show()
            startActivity(intent)
        }
        binding.rvDoa.apply {
            layoutManager = LinearLayoutManager(this@MenuDoaActivity, LinearLayoutManager.HORIZONTAL, false)
            this.adapter = this@MenuDoaActivity.adapter
        }
    }

    private fun setupViewModel() {
        doaViewModel = ViewModelProvider(this).get(DoaViewModel::class.java)

        doaViewModel.allDoas.observe(this) { listData ->
            adapter.setData(listData)
        }
    }
}