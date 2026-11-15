package com.itera.app.data.reminders

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlin.coroutines.cancellation.CancellationException

@HiltWorker
class ReminderReconcileWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val reconciler: ReminderReconciler,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = try {
        reconciler.reconcileAll()
        Result.success()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        if (runAttemptCount < 3) Result.retry() else Result.failure()
    }
}