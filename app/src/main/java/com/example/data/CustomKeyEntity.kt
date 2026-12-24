package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.hid.HidKeyCatalog

@Entity(tableName = "custom_keys")
data class CustomKeyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val subtitle: String,
    val modifiers: Int,
    val keyCode: Int,
    val colorKey: String,
    val sortOrder: Int,
    val pressCount: Int = 0
) {
    val comboText: String
        get() = HidKeyCatalog.formatCombo(modifiers, keyCode)

    val hexSignature: String
        get() = HidKeyCatalog.formatHex(modifiers, keyCode)
}
