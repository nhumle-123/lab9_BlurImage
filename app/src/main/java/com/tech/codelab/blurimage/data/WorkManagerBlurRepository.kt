package com.tech.codelab.blurimage.data

import android.content.Context
import android.net.Uri
import androidx.work.Data
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.tech.codelab.blurimage.KEY_BLUR_LEVEL
import com.tech.codelab.blurimage.KEY_IMAGE_URI
import com.tech.codelab.blurimage.getImageUri
import com.tech.codelab.blurimage.workers.BlurWorker
import com.tech.codelab.blurimage.workers.CleanupWorker
import com.tech.codelab.blurimage.workers.SaveImageToFileWorker
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class WorkManagerBlurRepository(context: Context) : BlurRepository {

    private val imageUri: Uri = context.getImageUri()
    private val workManager = WorkManager.getInstance(context)

    // Trạng thái đầu ra của WorkManager (ví dụ ảnh đã lưu xong)
    private val _outputWorkInfo = MutableStateFlow<WorkInfo?>(null)
    override val outputWorkInfo: Flow<WorkInfo?> get() = _outputWorkInfo

    /**
     * Tạo chuỗi WorkRequest để:
     * 1️⃣ Dọn file tạm
     * 2️⃣ Làm mờ ảnh (BlurWorker)
     * 3️⃣ Lưu ảnh kết quả (SaveImageToFileWorker)
     */
    override fun applyBlur(blurLevel: Int) {
        // Bước 1: Cleanup ảnh tạm
        var continuation = workManager.beginWith(
            OneTimeWorkRequest.from(CleanupWorker::class.java)
        )

        // Bước 2: Blur ảnh
        val blurRequest = OneTimeWorkRequestBuilder<BlurWorker>()
            .setInputData(createInputDataForWorkRequest(blurLevel, imageUri))
            .build()

        continuation = continuation.then(blurRequest)

        // Bước 3: Lưu ảnh kết quả ra file
        val saveRequest = OneTimeWorkRequestBuilder<SaveImageToFileWorker>().build()

        // Nối chain và chạy
        continuation = continuation.then(saveRequest)
        continuation.enqueue()
    }

    /**
     * Hủy các công việc WorkManager đang chạy
     */
    override fun cancelWork() {
        workManager.cancelAllWork()
    }

    /**
     * Tạo input data cho BlurWorker (chứa URI và mức độ làm mờ)
     */
    private fun createInputDataForWorkRequest(blurLevel: Int, imageUri: Uri): Data {
        return Data.Builder()
            .putString(KEY_IMAGE_URI, imageUri.toString())
            .putInt(KEY_BLUR_LEVEL, blurLevel)
            .build()
    }
}
