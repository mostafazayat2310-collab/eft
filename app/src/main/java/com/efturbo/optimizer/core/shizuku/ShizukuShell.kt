package com.efturbo.optimizer.core.shizuku

import android.content.pm.PackageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.InputStreamReader
import java.lang.reflect.Method

enum class ShizukuStatus {
    CONNECTED,
    PERMISSION_NEEDED,
    NOT_RUNNING
}

data class ShellResult(
    val exitCode: Int,
    val stdout: String,
    val stderr: String,
    val command: String
) {
    val isSuccess: Boolean get() = exitCode == 0
}

object ShizukuShell {
    const val REQUEST_CODE_SHIZUKU = 1004

    private val newProcessMethod: Method? by lazy {
        try {
            Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            ).apply { isAccessible = true }
        } catch (_: Throwable) {
            null
        }
    }

    fun getStatus(): ShizukuStatus {
        return try {
            if (!Shizuku.pingBinder()) {
                ShizukuStatus.NOT_RUNNING
            } else if (Shizuku.isPreV11()) {
                ShizukuStatus.NOT_RUNNING
            } else if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                ShizukuStatus.CONNECTED
            } else {
                ShizukuStatus.PERMISSION_NEEDED
            }
        } catch (_: Throwable) {
            ShizukuStatus.NOT_RUNNING
        }
    }

    fun requestPermission() {
        try {
            if (Shizuku.pingBinder() &&
                Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED
            ) {
                Shizuku.requestPermission(REQUEST_CODE_SHIZUKU)
            }
        } catch (_: Throwable) {
            // Ignored safely if binder dropped
        }
    }

    suspend fun run(command: String): ShellResult = withContext(Dispatchers.IO) {
        if (getStatus() != ShizukuStatus.CONNECTED) {
            return@withContext ShellResult(
                exitCode = -1,
                stdout = "",
                stderr = "Shizuku is not connected or permission denied",
                command = command
            )
        }
        try {
            val method = newProcessMethod ?: return@withContext ShellResult(
                exitCode = -2,
                stdout = "",
                stderr = "Shizuku newProcess unavailable on this device",
                command = command
            )
            val process = method.invoke(
                null,
                arrayOf("sh", "-c", command),
                null,
                null
            ) as Process

            val stdout = BufferedReader(InputStreamReader(process.inputStream)).use { it.readText() }.trim()
            val stderr = BufferedReader(InputStreamReader(process.errorStream)).use { it.readText() }.trim()
            val code = process.waitFor()
            process.destroy()
            ShellResult(code, stdout, stderr, command)
        } catch (t: Throwable) {
            ShellResult(-3, "", t.message ?: "Unknown error", command)
        }
    }

    suspend fun runRoot(command: String): ShellResult = withContext(Dispatchers.IO) {
        try {
            val process = ProcessBuilder("su", "-c", command)
                .redirectErrorStream(false)
                .start()
            val stdout = BufferedReader(InputStreamReader(process.inputStream)).use { it.readText() }.trim()
            val stderr = BufferedReader(InputStreamReader(process.errorStream)).use { it.readText() }.trim()
            val code = process.waitFor()
            process.destroy()
            ShellResult(code, stdout, stderr, "su -c $command")
        } catch (t: Throwable) {
            ShellResult(-1, "", t.message ?: "Root unavailable", "su -c $command")
        }
    }

    suspend fun isRootAvailable(): Boolean {
        return runRoot("id").stdout.contains("uid=0")
    }
}
