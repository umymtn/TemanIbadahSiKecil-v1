package com.example.temanibadahsikecil.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.temanibadahsikecil.R
import com.example.temanibadahsikecil.data.model.DoaModel
import com.example.temanibadahsikecil.databinding.ItemDoaBinding

class DoaAdapter(private val onDeleteClick: (DoaModel) -> Unit): RecyclerView.Adapter<DoaAdapter.DoaViewHolder>() {

    private var listDoa = listOf<DoaModel>()

    fun setData(newList: List<DoaModel>) {
        listDoa = newList
        notifyDataSetChanged()
    }

    inner class DoaViewHolder(val binding: ItemDoaBinding): RecyclerView.ViewHolder(binding.root){}

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DoaViewHolder {
        val binding = ItemDoaBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return DoaViewHolder(binding)
    }

    override fun getItemCount() = listDoa.size

    override fun onBindViewHolder(holder: DoaViewHolder, position: Int) {
        val doa = listDoa[position]
        val context = holder.itemView.context

        holder.binding.tvTitle.text = doa.title

        val imageResId = context.resources.getIdentifier(
            doa.imgSource,
            "drawable",
            context.packageName
        )

        if (imageResId !=0) {
            holder.binding.imgItem.setImageResource(imageResId)
        } else {
            holder.binding.imgItem.setImageResource(R.drawable.ic_launcher_background)
        }

        holder.itemView.setOnClickListener{
            onDeleteClick(doa)
        }

    }
}