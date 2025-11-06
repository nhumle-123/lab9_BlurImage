package com.tech.codelab.blurimage.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.work.WorkInfo
import com.tech.codelab.blurimage.BlurApplication
import com.tech.codelab.blurimage.data.BlurAmountData
import com.tech.codelab.blurimage.data.BlurRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map

class BlurViewModel(private val blurRepository: BlurRepository) : ViewModel() {

    internal val blurAmount = BlurAmountData.blurAmount

    // Theo dõi trạng thái UI
    private val _blurUiState = MutableStateFlow<BlurUiState>(BlurUiState.Default)
    val blurUiState: StateFlow<BlurUiState> = _blurUiState.asStateFlow()

    // Theo dõi tiến trình của WorkManager
    val outputWorkInfo = blurRepository.outputWorkInfo

    /**
     * Gọi repository để tạo WorkRequest làm mờ ảnh
     */
    fun applyBlur(blurLevel: Int) {
        blurRepository.applyBlur(blurLevel)
    }

    /**
     * Hủy tác vụ WorkManager đang chạy
     */
    fun cancelWork() {
        blurRepository.cancelWork()
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val blurRepository =
                    (this[APPLICATION_KEY] as BlurApplication).container.blurRepository
                BlurViewModel(blurRepository)
            }
        }
    }
}

sealed interface BlurUiState {
    object Default : BlurUiState
    object Loading : BlurUiState
    data class Complete(val outputUri: String) : BlurUiState
}
