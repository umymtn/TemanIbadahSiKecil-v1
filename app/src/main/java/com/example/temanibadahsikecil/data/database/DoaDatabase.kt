package com.example.temanibadahsikecil.data.database

import android.content.Context
import android.util.Log
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.temanibadahsikecil.data.dao.DoaDao
import com.example.temanibadahsikecil.data.model.DataConverter
import com.example.temanibadahsikecil.data.model.DoaModel
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.InputStreamReader

@Database(entities = [DoaModel::class], version = 3, exportSchema = false)
@TypeConverters(DataConverter::class)
abstract class DoaDatabase: RoomDatabase() {
    abstract fun doaDao(): DoaDao

    companion object {
        @Volatile
        private var INSTANCE: DoaDatabase? = null

        fun getDatabase(context: Context): DoaDatabase{
            return INSTANCE ?: synchronized(this){
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    DoaDatabase::class.java,
                    "doa_database2"
                )
                    .fallbackToDestructiveMigration(true)
                    .addCallback(DoaDatabaseCallback(context))
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class DoaDatabaseCallback(private val context: Context) : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)

            CoroutineScope(Dispatchers.IO).launch {
                val doaDao = getDatabase(context).doaDao()
                fillWithJsonData(context, doaDao)
            }
        }

        private fun fillWithJsonData(context: Context, dao: DoaDao) {
            try {
                val inputStream = context.assets.open("metadata_doa.json")
                val reader = InputStreamReader(inputStream)

                val type = object : TypeToken<List<DoaModel>>() {}.type
                val doaList: List<DoaModel> = Gson().fromJson(reader, type)

                dao.insertAll(doaList)
                Log.d("RoomDB", "✅ ALHAMDULILLAH! Berhasil memasukkan ${doaList.size} doa ke database.")

            } catch (e: Exception) {
                // 3. TAMPILKAN ERROR DI LOGCAT JIKA GAGAL
                Log.e("RoomDB", "❌ GAGAL INSERT DATA JSON: ${e.message}")
                e.printStackTrace()
            }
        }
    }
}