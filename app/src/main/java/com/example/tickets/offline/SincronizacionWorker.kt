package com.example.tickets.offline

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

class SincronizacionWorker(
    contexto: Context,
    parametros: WorkerParameters,
) : CoroutineWorker(contexto, parametros) {

    override suspend fun doWork(): Result {
        val resultado = GestorOffline.obtener(applicationContext).sincronizar(programarSiQuedan = false)
        return if (resultado.falloTemporal) Result.retry() else Result.success()
    }

    companion object {
        private const val NOMBRE_TRABAJO = "sincronizacion_pendientes"

        fun programar(contexto: Context) {
            val restricciones = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val solicitud = OneTimeWorkRequestBuilder<SincronizacionWorker>()
                .setConstraints(restricciones)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(contexto.applicationContext).enqueueUniqueWork(
                NOMBRE_TRABAJO,
                ExistingWorkPolicy.APPEND_OR_REPLACE,
                solicitud,
            )
        }
    }
}