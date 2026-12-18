package com.ironfocus.app.data.preferences

import android.content.Context
import android.content.Intent
import com.ironfocus.app.domain.model.WhitelistMode
import java.io.File
import java.util.Properties

data class LockIpcSnapshot(
    val isLocked: Boolean = false,
    val endElapsedRealtime: Long = 0L,
    val isCallActive: Boolean = false,
    val whitelistMode: WhitelistMode = WhitelistMode.CALLS_ONLY,
    val whitelistPackages: Set<String> = emptySet()
)

object CrossProcessLockState {
    const val ACTION_LOCK_IPC_UPDATED = "com.ironfocus.app.action.LOCK_IPC_UPDATED"
    const val ACTION_ASSERT_OVERLAY_IPC = "com.ironfocus.app.action.ASSERT_OVERLAY_IPC"
    const val ACTION_INCREMENT_BLOCKED_IPC = "com.ironfocus.app.action.INCREMENT_BLOCKED_IPC"

    private const val FILE_NAME = "ironfocus_lock_ipc.properties"
    private const val TMP_FILE_NAME = "ironfocus_lock_ipc.properties.tmp"

    @Volatile
    private var lastObservedModified: Long = -1L

    @Volatile
    private var cachedSnapshot: LockIpcSnapshot = LockIpcSnapshot()

    private fun stateFile(context: Context): File {
        val dpContext = context.createDeviceProtectedStorageContext()
        return File(dpContext.filesDir, FILE_NAME)
    }

    private fun tmpFile(context: Context): File {
        val dpContext = context.createDeviceProtectedStorageContext()
        return File(dpContext.filesDir, TMP_FILE_NAME)
    }

    @Synchronized
    fun write(context: Context, snapshot: LockIpcSnapshot) {
        cachedSnapshot = snapshot
        runCatching {
            val props = Properties().apply {
                setProperty("isLocked", snapshot.isLocked.toString())
                setProperty("endElapsedRealtime", snapshot.endElapsedRealtime.toString())
                setProperty("isCallActive", snapshot.isCallActive.toString())
                setProperty("whitelistMode", snapshot.whitelistMode.name)
                setProperty("whitelistPackages", snapshot.whitelistPackages.joinToString(","))
            }
            val tmp = tmpFile(context)
            tmp.parentFile?.mkdirs()
            tmp.outputStream().use { out ->
                props.store(out, null)
            }
            val target = stateFile(context)
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
            lastObservedModified = target.lastModified()
        }
        runCatching {
            val intent = Intent(ACTION_LOCK_IPC_UPDATED).setPackage(context.packageName)
            context.sendBroadcast(intent)
        }
    }

    @Synchronized
    fun read(context: Context, forceReload: Boolean = false): LockIpcSnapshot {
        val file = stateFile(context)
        if (!file.exists()) {
            cachedSnapshot = LockIpcSnapshot()
            lastObservedModified = -1L
            return cachedSnapshot
        }
        val modified = file.lastModified()
        if (!forceReload && modified == lastObservedModified && lastObservedModified > 0L) {
            return cachedSnapshot
        }
        val parsed = runCatching {
            val props = Properties()
            file.inputStream().use { props.load(it) }
            val modeRaw = props.getProperty("whitelistMode", WhitelistMode.CALLS_ONLY.name)
            val mode = runCatching { WhitelistMode.valueOf(modeRaw) }
                .getOrDefault(WhitelistMode.CALLS_ONLY)
            val pkgsRaw = props.getProperty("whitelistPackages", "")
            val pkgs = pkgsRaw.split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toSet()

            LockIpcSnapshot(
                isLocked = props.getProperty("isLocked", "false").toBoolean(),
                endElapsedRealtime = props.getProperty("endElapsedRealtime", "0").toLongOrNull() ?: 0L,
                isCallActive = props.getProperty("isCallActive", "false").toBoolean(),
                whitelistMode = mode,
                whitelistPackages = pkgs
            )
        }.getOrDefault(LockIpcSnapshot())

        cachedSnapshot = parsed
        lastObservedModified = modified
        return parsed
    }
}
