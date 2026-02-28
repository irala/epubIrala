package com.irala.epubirala

import android.app.Application
import androidx.room.Room
import com.irala.epubirala.data.db.AppDatabase

class EpubIralaApp : Application() {

    val database: AppDatabase by lazy {
        Room.databaseBuilder(
            applicationContext,
            AppDatabase::class.java,
            "epubirala_db"
        ).build()
    }
}
