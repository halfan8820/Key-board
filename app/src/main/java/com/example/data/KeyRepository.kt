package com.example.data

import com.example.hid.HidModifiers
import kotlinx.coroutines.flow.Flow

class KeyRepository(private val dao: CustomKeyDao) {

    val allKeys: Flow<List<CustomKeyEntity>> = dao.observeAll()

    suspend fun ensureDefaultKeysSeeded() {
        if (dao.count() == 0) {
            dao.insertAll(defaultStarterPack(startOrder = 0))
        }
    }

    suspend fun saveKey(
        existingId: Long?,
        label: String,
        subtitle: String,
        modifiers: Int,
        keyCode: Int,
        colorKey: String,
        existingSortOrder: Int?,
        existingPressCount: Int
    ): Long {
        val cleanLabel = label.trim().uppercase()
        val cleanSubtitle = subtitle.trim()
        return if (existingId == null || existingId == 0L) {
            val nextOrder = dao.maxSortOrder() + 1
            dao.insert(
                CustomKeyEntity(
                    label = cleanLabel,
                    subtitle = cleanSubtitle,
                    modifiers = modifiers,
                    keyCode = keyCode,
                    colorKey = colorKey,
                    sortOrder = nextOrder,
                    pressCount = 0
                )
            )
        } else {
            val updated = CustomKeyEntity(
                id = existingId,
                label = cleanLabel,
                subtitle = cleanSubtitle,
                modifiers = modifiers,
                keyCode = keyCode,
                colorKey = colorKey,
                sortOrder = existingSortOrder ?: (dao.maxSortOrder() + 1),
                pressCount = existingPressCount
            )
            dao.update(updated)
            existingId
        }
    }

    suspend fun deleteKey(key: CustomKeyEntity) {
        dao.delete(key)
    }

    suspend fun incrementPressCount(id: Long) {
        dao.incrementPressCount(id)
    }

    suspend fun swapOrder(first: CustomKeyEntity, second: CustomKeyEntity) {
        val updatedFirst = first.copy(sortOrder = second.sortOrder)
        val updatedSecond = second.copy(sortOrder = first.sortOrder)
        dao.updateAll(listOf(updatedFirst, updatedSecond))
    }

    suspend fun appendVideoEditorPack() {
        val startOrder = dao.maxSortOrder() + 1
        dao.insertAll(defaultStarterPack(startOrder))
    }

    private fun defaultStarterPack(startOrder: Int): List<CustomKeyEntity> = listOf(
        CustomKeyEntity(
            label = "SPACE",
            subtitle = "Play / Pause Timeline",
            modifiers = HidModifiers.NONE,
            keyCode = 0x2C,
            colorKey = "orange",
            sortOrder = startOrder
        ),
        CustomKeyEntity(
            label = "C",
            subtitle = "Cut / Razor Tool",
            modifiers = HidModifiers.NONE,
            keyCode = 0x06,
            colorKey = "cyan",
            sortOrder = startOrder + 1
        ),
        CustomKeyEntity(
            label = "UNDO",
            subtitle = "Step Backward",
            modifiers = HidModifiers.CTRL,
            keyCode = 0x1D,
            colorKey = "amber",
            sortOrder = startOrder + 2
        ),
        CustomKeyEntity(
            label = "REDO",
            subtitle = "Step Forward",
            modifiers = HidModifiers.CTRL or HidModifiers.SHIFT,
            keyCode = 0x1D,
            colorKey = "indigo",
            sortOrder = startOrder + 3
        ),
        CustomKeyEntity(
            label = "SAVE",
            subtitle = "Quick Save Project",
            modifiers = HidModifiers.CTRL,
            keyCode = 0x16,
            colorKey = "mint",
            sortOrder = startOrder + 4
        )
    )
}
