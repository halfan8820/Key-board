package com.example

import android.app.Application
import com.example.data.KeyDeckDatabase
import com.example.data.KeyRepository
import com.example.hid.BluetoothHidManager

class KeyDeckApp : Application() {
    lateinit var keyRepository: KeyRepository
        private set

    lateinit var bluetoothHidManager: BluetoothHidManager
        private set

    override fun onCreate() {
        super.onCreate()
        val database = KeyDeckDatabase.getInstance(this)
        keyRepository = KeyRepository(database.customKeyDao())
        bluetoothHidManager = BluetoothHidManager(this)
    }
}
