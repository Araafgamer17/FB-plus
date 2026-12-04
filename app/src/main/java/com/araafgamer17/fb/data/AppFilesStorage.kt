package com.araafgamer17.fb.data

import android.content.Context
import android.os.Environment
import java.io.File

/**
 * Manages FB+'s scoped external files directory at:
 * `/storage/emulated/0/Android/data/com.araafgamer17.fb/files/`
 * without requiring legacy storage permissions.
 */
object AppFilesStorage {

    private const val SCRIPTS_DIR = "Scripts"
    private const val INFO_FILE = "fbplus_info.txt"

    fun ensureInitialized(context: Context): File? {
        return runCatching {
            val filesDir = context.getExternalFilesDir(null) ?: return null
            if (!filesDir.exists()) filesDir.mkdirs()

            val downloadsDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            if (downloadsDir != null && !downloadsDir.exists()) downloadsDir.mkdirs()

            val scriptsDir = File(filesDir, SCRIPTS_DIR)
            if (!scriptsDir.exists()) scriptsDir.mkdirs()

            val infoFile = File(filesDir, INFO_FILE)
            if (!infoFile.exists()) {
                infoFile.writeText(
                    "FB+ App Files Directory\n" +
                        "Package: ${context.packageName}\n" +
                        "Downloads: ${downloadsDir?.absolutePath ?: ""}\n" +
                        "Scripts: ${scriptsDir.absolutePath}\n",
                )
            }
            filesDir
        }.getOrNull()
    }

    fun getDisplayPath(context: Context): String {
        val dir = context.getExternalFilesDir(null)
        return dir?.absolutePath ?: "/storage/emulated/0/Android/data/${context.packageName}/files"
    }

    fun exportCustomScripts(context: Context, customCss: String, customJs: String): File? {
        return runCatching {
            val filesDir = ensureInitialized(context) ?: return null
            val scriptsDir = File(filesDir, SCRIPTS_DIR).apply { if (!exists()) mkdirs() }
            File(scriptsDir, "custom.css").writeText(customCss)
            File(scriptsDir, "custom.js").writeText(customJs)
            scriptsDir
        }.getOrNull()
    }
}
