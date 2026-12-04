package com.araafgamer17.fb.webview

import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.webkit.CookieManager
import android.webkit.URLUtil
import com.araafgamer17.fb.R
import com.araafgamer17.fb.data.AppFilesStorage

object FbPlatformActions {

    fun openExternalUrl(context: Context, rawUrl: String): Boolean {
        val cleanUrl = FbWebHelper.unwrapFacebookRedirect(rawUrl)
        val uri = runCatching { Uri.parse(cleanUrl) }.getOrNull() ?: return false
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    fun shareUrl(context: Context, url: String, title: String? = null) {
        val cleanUrl = FbWebHelper.unwrapFacebookRedirect(url)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, cleanUrl)
            if (!title.isNullOrBlank()) {
                putExtra(Intent.EXTRA_SUBJECT, title)
            }
        }
        val chooser = Intent.createChooser(sendIntent, context.getString(R.string.nav_share)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }

    fun copyToClipboard(context: Context, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return
        val clean = FbWebHelper.unwrapFacebookRedirect(text)
        clipboard.setPrimaryClip(ClipData.newPlainText("FB+", clean))
    }

    fun enqueueDownload(
        context: Context,
        url: String,
        userAgent: String? = null,
        contentDisposition: String? = null,
        mimeType: String? = null,
        saveToAppFolder: Boolean = true,
    ): Boolean {
        if (url.startsWith("blob:") || url.startsWith("data:")) {
            return false
        }
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase()
        if (scheme != "http" && scheme != "https") return false

        val resolvedMime = mimeType ?: inferImageMime(url)
        val fileName = URLUtil.guessFileName(url, contentDisposition, resolvedMime)
            .ifBlank { "fbplus_download_${System.currentTimeMillis()}" }

        AppFilesStorage.ensureInitialized(context)

        val request = DownloadManager.Request(uri).apply {
            setTitle(fileName)
            setDescription(context.getString(R.string.app_name))
            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            resolvedMime?.let { setMimeType(it) }
            val cookies = CookieManager.getInstance().getCookie(url)
            if (!cookies.isNullOrEmpty()) {
                addRequestHeader("Cookie", cookies)
            }
            if (!userAgent.isNullOrBlank()) {
                addRequestHeader("User-Agent", userAgent)
            }
            if (saveToAppFolder || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, fileName)
            } else {
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
            }
        }

        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager ?: return false
        return runCatching {
            dm.enqueue(request)
            true
        }.getOrDefault(false)
    }

    private fun inferImageMime(url: String): String? {
        val lower = url.lowercase()
        return when {
            lower.contains(".png") -> "image/png"
            lower.contains(".webp") -> "image/webp"
            lower.contains(".gif") -> "image/gif"
            lower.contains(".mp4") -> "video/mp4"
            lower.contains(".jpg") || lower.contains(".jpeg") -> "image/jpeg"
            else -> null
        }
    }
}
