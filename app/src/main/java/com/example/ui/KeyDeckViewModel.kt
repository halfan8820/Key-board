package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.CustomKeyEntity
import com.example.data.KeyRepository
import com.example.hid.BluetoothHidManager
import com.example.hid.BluetoothUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ActiveSheet {
    data object None : ActiveSheet
    data object Bluetooth : ActiveSheet
    data object DeckManager : ActiveSheet
    data class KeyEditor(val keyToEdit: CustomKeyEntity?) : ActiveSheet
}

class KeyDeckViewModel(
    private val keyRepository: KeyRepository,
    private val bluetoothHidManager: BluetoothHidManager
) : ViewModel() {

    val keys: StateFlow<List<CustomKeyEntity>> = keyRepository.allKeys
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val bluetoothState: StateFlow<BluetoothUiState> = bluetoothHidManager.state

    private val _activeSheet = MutableStateFlow<ActiveSheet>(ActiveSheet.None)
    val activeSheet: StateFlow<ActiveSheet> = _activeSheet.asStateFlow()

    private val _isFocusMode = MutableStateFlow(false)
    val isFocusMode: StateFlow<Boolean> = _isFocusMode.asStateFlow()

    private val _jumpToKeyId = MutableStateFlow<Long?>(null)
    val jumpToKeyId: StateFlow<Long?> = _jumpToKeyId.asStateFlow()

    private var activeHeldKeyId: Long? = null

    init {
        viewModelScope.launch {
            keyRepository.ensureDefaultKeysSeeded()
        }
        if (bluetoothHidManager.hasRequiredPermissions()) {
            bluetoothHidManager.ensureHidServiceStarted()
        }
    }

    fun openBluetoothSheet() {
        bluetoothHidManager.refreshStatus()
        _activeSheet.value = ActiveSheet.Bluetooth
    }

    fun openDeckManager() {
        _activeSheet.value = ActiveSheet.DeckManager
    }

    fun openNewKeyEditor() {
        _activeSheet.value = ActiveSheet.KeyEditor(null)
    }

    fun openEditKeyEditor(key: CustomKeyEntity) {
        _activeSheet.value = ActiveSheet.KeyEditor(key)
    }

    fun dismissSheet() {
        _activeSheet.value = ActiveSheet.None
    }

    fun setFocusMode(enabled: Boolean) {
        _isFocusMode.value = enabled
    }

    fun toggleFocusMode() {
        _isFocusMode.value = !_isFocusMode.value
    }

    fun consumeJumpTarget() {
        _jumpToKeyId.value = null
    }

    fun requestJumpToKey(keyId: Long) {
        _jumpToKeyId.value = keyId
    }

    fun pressKeyDown(key: CustomKeyEntity) {
        activeHeldKeyId = key.id
        bluetoothHidManager.sendKeyDown(key.modifiers, key.keyCode)
        viewModelScope.launch {
            keyRepository.incrementPressCount(key.id)
        }
    }

    fun releaseActiveKey() {
        if (activeHeldKeyId != null || bluetoothState.value.isKeyHeld) {
            activeHeldKeyId = null
            bluetoothHidManager.sendKeyUp()
        }
    }

    fun saveKey(
        existing: CustomKeyEntity?,
        label: String,
        subtitle: String,
        modifiers: Int,
        keyCode: Int,
        colorKey: String
    ) {
        viewModelScope.launch {
            val savedId = keyRepository.saveKey(
                existingId = existing?.id,
                label = label,
                subtitle = subtitle,
                modifiers = modifiers,
                keyCode = keyCode,
                colorKey = colorKey,
                existingSortOrder = existing?.sortOrder,
                existingPressCount = existing?.pressCount ?: 0
            )
            _activeSheet.value = ActiveSheet.None
            _jumpToKeyId.value = savedId
        }
    }

    fun deleteKey(key: CustomKeyEntity) {
        viewModelScope.launch {
            keyRepository.deleteKey(key)
            _activeSheet.value = ActiveSheet.None
        }
    }

    fun moveKeyOrder(index: Int, delta: Int) {
        val list = keys.value
        val target = index + delta
        if (index !in list.indices || target !in list.indices) return
        viewModelScope.launch {
            keyRepository.swapOrder(list[index], list[target])
        }
    }

    fun addVideoEditorPack() {
        viewModelScope.launch {
            keyRepository.appendVideoEditorPack()
        }
    }

    fun refreshBluetooth() {
        bluetoothHidManager.refreshStatus()
        if (bluetoothHidManager.hasRequiredPermissions()) {
            bluetoothHidManager.ensureHidServiceStarted()
        }
    }

    fun onPermissionsResult() {
        bluetoothHidManager.refreshStatus()
        if (bluetoothHidManager.hasRequiredPermissions()) {
            bluetoothHidManager.ensureHidServiceStarted()
        }
    }

    fun startHidService() {
        bluetoothHidManager.ensureHidServiceStarted()
    }

    fun stopHidService() {
        bluetoothHidManager.stopHidService()
    }

    fun connectToDevice(address: String) {
        bluetoothHidManager.connectToAddress(address)
    }

    fun disconnectHost() {
        bluetoothHidManager.disconnectHost()
    }

    override fun onCleared() {
        releaseActiveKey()
        super.onCleared()
    }

    class Factory(
        private val keyRepository: KeyRepository,
        private val bluetoothHidManager: BluetoothHidManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return KeyDeckViewModel(keyRepository, bluetoothHidManager) as T
        }
    }
}
