package com.sid_imp.leaf.fastboot

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.sid_imp.leaf.util.LeafLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class LogCollectionResult(
    val success: Boolean,
    val message: String,
    val fileName: String = "",
    val shareUri: Uri? = null,
    val capturedCount: Int = 0
)

object DeviceLogCollector {

    suspend fun collectAndPackageLogs(
        context: Context,
        mode: FastbootMode,
        adbDevice: AdbUsbDevice?,
        fastbootDevice: FastbootDevice?,
        sessionLogs: List<String>,
        isCancelled: () -> Boolean,
        onProgress: (label: String, percent: Int) -> Unit
    ): LogCollectionResult = withContext(Dispatchers.IO) {
        if (mode == FastbootMode.DISCONNECTED || mode == FastbootMode.RECONNECTING) {
            return@withContext LogCollectionResult(
                success = false,
                message = "No phone connected in OS ADB, Recovery ADB, Bootloader, or FastbootD."
            )
        }
        if (mode == FastbootMode.ADB_SIDELOAD) {
            return@withContext LogCollectionResult(
                success = false,
                message = "Device is in ADB Sideload mode (shell unavailable). Switch to Recovery ADB, OS ADB, Bootloader, or FastbootD."
            )
        }

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val modeTag = mode.name.lowercase(Locale.US)
        val bundleName = "LeafFlasher_Logs_${modeTag}_$timestamp"
        val entries = linkedMapOf<String, String>()
        val capturedNames = mutableListOf<String>()
        var capturedOk = 0

        fun checkCancelled(): Boolean = isCancelled()

        suspend fun probeSuBinary(): String? {
            val adb = adbDevice ?: return null
            val probeCmd = "for p in su /debug_ramdisk/su /sbin/su /system/bin/su /system/xbin/su /data/adb/ksu/bin/su /data/adb/ap/bin/su /data/adb/magisk/su; do " +
                "if command -v \"\$p\" >/dev/null 2>&1 || [ -x \"\$p\" ]; then " +
                "if \"\$p\" -c id 2>/dev/null | grep -q 'uid=0'; then echo \"\$p\"; break; fi; " +
                "fi; done"
            val (_, out) = adb.executeShellChecked(probeCmd, timeoutMs = 6000L)
            return out.lineSequence().firstOrNull { it.isNotBlank() && it != "Done" }?.trim()?.takeIf { it.isNotBlank() }
        }

        suspend fun runAdbShell(
            fileName: String,
            cmd: String,
            progressLabel: String,
            percent: Int,
            timeoutMs: Long = 12000L
        ): String? {
            if (checkCancelled()) return null
            val adb = adbDevice ?: return null
            onProgress(progressLabel, percent)
            val (_, out) = adb.executeCommand("shell:$cmd", timeoutMs = timeoutMs)
            val clean = out.trim()
            val cleanedLines = clean.lineSequence()
                .filterNot { it.contains("inaccessible or not found", ignoreCase = true) }
                .joinToString("\n")
                .trim()
            if (cleanedLines.isNotEmpty() && cleanedLines != "Command completed") {
                entries[fileName] = cleanedLines + "\n"
                capturedNames.add(fileName)
                capturedOk++
                return cleanedLines
            }
            return null
        }

        suspend fun runFastbootQuery(
            fileName: String,
            command: String,
            progressLabel: String,
            percent: Int
        ) {
            if (checkCancelled()) return
            val fb = fastbootDevice ?: return
            onProgress(progressLabel, percent)
            val lines = mutableListOf<String>()
            val resp = fb.sendCommand(command, timeoutMs = 12000) { info ->
                if (info.isNotBlank()) lines.add(info)
            }
            if (resp.payload.isNotBlank()) {
                lines.add("${resp.type.name}: ${resp.payload}")
            } else {
                lines.add(resp.type.name)
            }
            val body = lines.joinToString("\n").trim()
            if (body.isNotEmpty()) {
                entries[fileName] = body + "\n"
                capturedNames.add(fileName)
                if (resp.isSuccess || lines.size > 1) capturedOk++
            }
        }

        if (mode == FastbootMode.ADB || mode == FastbootMode.ADB_RECOVERY) {
            val adb = adbDevice
            if (adb == null || !adb.isConnected) {
                return@withContext LogCollectionResult(
                    success = false,
                    message = "ADB connection lost before log capture."
                )
            }

            val suBin = probeSuBinary()
            fun withRootFallback(normalCmd: String, fallbackNote: String = ""): String {
                val rootPart = if (suBin != null) " || $suBin -c '$normalCmd' 2>/dev/null" else ""
                val notePart = if (fallbackNote.isNotBlank()) " || echo '$fallbackNote'" else ""
                return "($normalCmd 2>/dev/null$rootPart$notePart)"
            }

            runAdbShell(
                "recovery.log",
                "for p in /tmp/recovery.log /cache/recovery/last_log /cache/recovery/last_kmsg; do [ -r \"\$p\" ] && echo \"=== \$p ===\" && cat \"\$p\"; done",
                "Pulling recovery.log & last_log...",
                10,
                timeoutMs = 14000L
            )

            val logcatText = runAdbShell(
                "logcat.log",
                "logcat -b main,system,crash,events,kernel -d -v threadtime -t 3000 2>/dev/null || logcat -b main,system,crash -d -v threadtime -t 2500 2>/dev/null || logcat -d -v threadtime -t 2500 2>&1",
                "Capturing logcat...",
                18,
                timeoutMs = 18000L
            ) ?: ""

            val dmesgCmd = if (suBin != null) {
                "dmesg 2>/dev/null || $suBin -c dmesg 2>/dev/null || logcat -b kernel -d -v threadtime -t 2500 2>/dev/null"
            } else {
                "dmesg 2>/dev/null || logcat -b kernel -d -v threadtime -t 2500 2>/dev/null"
            }
            val dmesgText = runAdbShell(
                "dmesg.log",
                dmesgCmd,
                "Capturing kernel dmesg...",
                28,
                timeoutMs = 15000L
            ) ?: ""

            if (dmesgText.isNotEmpty()) {
                val fsRx = Regex("ext4|f2fs|vfat|fat|erofs", RegexOption.IGNORE_CASE)
                val fsLines = dmesgText.lines().filter { fsRx.containsMatchIn(it) }
                entries["fs_errors.log"] = (if (fsLines.isEmpty()) "(no ext4/f2fs/fat lines in dmesg)" else fsLines.joinToString("\n")) + "\n"
                capturedNames.add("fs_errors.log")

                val issueRx = Regex("panic|error|fail|oops|bug:", RegexOption.IGNORE_CASE)
                val issueLines = dmesgText.lines().filter { issueRx.containsMatchIn(it) }
                entries["kernel_issues.log"] = (if (issueLines.isEmpty()) "(no panic/error/fail lines in dmesg)" else issueLines.joinToString("\n")) + "\n"
                capturedNames.add("kernel_issues.log")
            }

            val lastBootCmd = if (suBin != null) {
                "cat /proc/last_kmsg 2>/dev/null || $suBin -c 'cat /proc/last_kmsg' 2>/dev/null; echo '--- PSTORE ---'; cat /sys/fs/pstore/* 2>/dev/null || $suBin -c 'cat /sys/fs/pstore/*' 2>/dev/null; echo '--- CMDLINE & VERSION ---'; cat /proc/cmdline /proc/version 2>/dev/null"
            } else {
                "cat /proc/last_kmsg 2>/dev/null; echo '--- PSTORE ---'; cat /sys/fs/pstore/* 2>/dev/null; echo '--- CMDLINE & VERSION ---'; cat /proc/cmdline /proc/version 2>/dev/null"
            }
            runAdbShell(
                "last_boot.log",
                lastBootCmd,
                "Capturing last_boot & pstore...",
                36,
                timeoutMs = 12000L
            )

            val adbSteps = listOf(
                Triple("props.log", "getprop", 42),
                Triple("ps.log", "ps -A 2>/dev/null || ps -ef 2>/dev/null || ps", 47),
                Triple("mount.log", "mount", 52),
                Triple("df.log", "df -h", 56),
                Triple("lsof.log", withRootFallback("lsof"), 61),
                Triple("lsmod.log", withRootFallback("lsmod"), 65),
                Triple("selinux.log", "getenforce 2>/dev/null || cat /sys/fs/selinux/enforce 2>/dev/null", 68),
                Triple("block_devices.log", "ls -la /dev/block/ 2>/dev/null; echo '--- by-name ---'; ls -la /dev/block/by-name/ /dev/block/bootdevice/by-name/ 2>/dev/null", 72),
                Triple("blkid.log", withRootFallback("blkid"), 75),
                Triple("init_status.log", "(ps -A 2>/dev/null || ps) | grep -i init", 78),
                Triple("crashdumps.log", "(ps -A 2>/dev/null || ps) | grep -i crash_dump", 81),
                Triple("zygote_pid.log", "pidof zygote zygote64 2>/dev/null", 84),
                Triple("dumpsys_summary.log", "dumpsys -l 2>/dev/null; echo '--- BATTERY ---'; dumpsys battery 2>/dev/null", 85)
            )
            for ((fname, shCmd, pct) in adbSteps) {
                if (checkCancelled()) break
                runAdbShell(fname, shCmd, "Collecting $fname...", pct, timeoutMs = 10000L)
            }

            val sfPidRaw = runAdbShell(
                "surfaceflinger_pid.log",
                "pidof surfaceflinger 2>/dev/null",
                "Checking surfaceflinger PID...",
                86,
                timeoutMs = 6000L
            ).orEmpty()

            val tombCmd = if (suBin != null) {
                "ls -la /data/tombstones/ 2>/dev/null; for f in /data/tombstones/tombstone_*; do [ -f \"\$f\" ] && echo \"=== \$f ===\" && (cat \"\$f\" 2>/dev/null || $suBin -c \"cat '\$f'\" 2>/dev/null); done | head -n 3500"
            } else {
                "ls -la /data/tombstones/ 2>/dev/null; for f in /data/tombstones/tombstone_*; do [ -r \"\$f\" ] && echo \"=== \$f ===\" && cat \"\$f\"; done | head -n 3500"
            }
            runAdbShell(
                "tombstones.log",
                tombCmd,
                "Checking tombstones (/data/tombstones)...",
                90,
                timeoutMs = 14000L
            )

            val pidMatch = Regex("\\b(\\d+)\\b").find(sfPidRaw)
            if (pidMatch != null && mode == FastbootMode.ADB && !checkCancelled() && suBin != null) {
                val sfPid = pidMatch.groupValues[1]
                runAdbShell(
                    "debuggerd_surfaceflinger.log",
                    "debuggerd $sfPid 2>/dev/null || $suBin -c 'debuggerd $sfPid' 2>/dev/null",
                    "Capturing debuggerd ($sfPid)...",
                    93,
                    timeoutMs = 10000L
                )
            }
            if (logcatText.isEmpty() && dmesgText.isEmpty() && capturedOk == 0) {
                LeafLogger.log("Grab logs: device returned no output in ${mode.name}")
            }
        } else if (mode.isBootloaderOrFastbootd) {
            val fb = fastbootDevice
            if (fb == null || !fb.isConnected) {
                return@withContext LogCollectionResult(
                    success = false,
                    message = "Fastboot connection lost before log capture."
                )
            }
            runFastbootQuery("fastboot_getvar_all.log", "getvar:all", "Reading fastboot getvar:all...", 25)
            runFastbootQuery("fastboot_userspace_snapshot.log", "getvar:is-userspace", "Checking FastbootD state...", 45)
            runFastbootQuery("fastboot_snapshot_status.log", "getvar:snapshot-update-status", "Checking snapshot status...", 60)
            runFastbootQuery("fastboot_oem_device_info.log", "oem device-info", "Reading OEM device-info...", 75)
            runFastbootQuery("fastboot_oem_dmesg.log", "oem dmesg", "Reading OEM dmesg...", 88)
            runFastbootQuery("fastboot_oem_last_dmesg.log", "oem last_dmesg", "Reading OEM last_dmesg...", 94)
        }

        if (checkCancelled()) {
            return@withContext LogCollectionResult(success = false, message = "Log capture cancelled.")
        }

        onProgress("Packing ZIP bundle...", 97)
        entries["00_summary.txt"] = buildString {
            appendLine("Leaf Flasher Android — Diagnostic Log Bundle")
            appendLine("Timestamp: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.US).format(Date())}")
            appendLine("Host Phone: ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE})")
            appendLine("Target Mode: ${mode.name}")
            appendLine("Collected Sections: $capturedOk")
            appendLine()
            appendLine("Files:")
            capturedNames.forEach { appendLine("- $it") }
        }
        if (sessionLogs.isNotEmpty()) {
            entries["leaves_session.log"] = sessionLogs.joinToString("\n") + "\n"
        }

        val zipFileName = "$bundleName.zip"
        val shareDir = File(context.cacheDir, "shared_logs").apply { if (!exists()) mkdirs() }
        val shareZipFile = File(shareDir, zipFileName)
        ZipOutputStream(BufferedOutputStream(FileOutputStream(shareZipFile))).use { zos ->
            for ((name, text) in entries) {
                zos.putNextEntry(ZipEntry("$bundleName/$name"))
                zos.write(text.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
        }

        // Export copy to Downloads/LeafFlasher/logs/
        var exportedDesc = "Downloads/LeafFlasher/logs/$zipFileName"
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, zipFileName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/zip")
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/LeafFlasher/logs")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val itemUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (itemUri != null) {
                    resolver.openOutputStream(itemUri)?.use { out ->
                        shareZipFile.inputStream().use { inp -> inp.copyTo(out) }
                    }
                    values.clear()
                    values.put(MediaStore.Downloads.IS_PENDING, 0)
                    resolver.update(itemUri, values, null, null)
                }
            } else {
                @Suppress("DEPRECATION")
                val pubDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "LeafFlasher/logs")
                pubDir.mkdirs()
                shareZipFile.copyTo(File(pubDir, zipFileName), overwrite = true)
            }
        } catch (e: Exception) {
            exportedDesc = shareZipFile.name
            LeafLogger.logError("Public Downloads mirror skipped, cached copy ready", e)
        }

        val shareUri = try {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", shareZipFile)
        } catch (_: Exception) {
            null
        }

        onProgress("Log bundle ready", 100)
        if (capturedOk == 0) {
            return@withContext LogCollectionResult(
                success = false,
                message = "Target blocked all log queries. Saved host log -> $exportedDesc",
                fileName = zipFileName,
                shareUri = shareUri,
                capturedCount = 0
            )
        }

        LogCollectionResult(
            success = true,
            message = "Saved $capturedOk logs -> $exportedDesc",
            fileName = zipFileName,
            shareUri = shareUri,
            capturedCount = capturedOk
        )
    }
}
