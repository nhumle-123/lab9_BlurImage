package com.tech.codelab.blurimage.workers

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.tech.codelab.blurimage.DELAY_TIME_MILLIS
import com.tech.codelab.blurimage.KEY_BLUR_LEVEL
import com.tech.codelab.blurimage.KEY_IMAGE_URI
import com.tech.codelab.blurimage.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val TAG = "BlurWorker"

/**
 * Worker thực hiện làm mờ (blur) hình ảnh bằng coroutine.
 */
class BlurWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val resourceUri = inputData.getString(KEY_IMAGE_URI)
        val blurLevel = inputData.getInt(KEY_BLUR_LEVEL, 1)

        // Gửi thông báo khi bắt đầu
        makeStatusNotification(
            applicationContext.getString(R.string.blurring_image),
            applicationContext
        )

        // Giả lập thời gian xử lý chậm
        delay(DELAY_TIME_MILLIS)

        try {
            require(!resourceUri.isNullOrBlank()) {
                val errorMessage =
                    applicationContext.getString(R.string.invalid_input_uri)
                Log.e(TAG, errorMessage)
                errorMessage
            }

            Log.d(TAG, "Bắt đầu làm mờ ảnh từ URI: $resourceUri")

            // Đọc ảnh gốc
            val resolver = applicationContext.contentResolver
            val picture = resolver.openInputStream(Uri.parse(resourceUri))?.use { input ->
                BitmapFactory.decodeStream(input)
            } ?: throw IllegalArgumentException("Không đọc được ảnh từ URI: $resourceUri")

            // Áp dụng hiệu ứng blur
            val output = blurBitmap(picture, blurLevel)

            // Ghi ảnh đã xử lý ra file tạm
            val outputUri = writeBitmapToFile(applicationContext, output)
            Log.d(TAG, "Ảnh đã được lưu tạm tại: $outputUri")

            // Trả kết quả lại cho WorkManager
            val outputData = workDataOf(KEY_IMAGE_URI to outputUri.toString())

            makeStatusNotification(
                "Làm mờ hoàn tất! Ảnh lưu tại: $outputUri",
                applicationContext
            )

            Result.success(outputData)
        } catch (throwable: Throwable) {
            Log.e(TAG, "Lỗi khi làm mờ ảnh", throwable)
            Result.failure()
        }
    }
}
