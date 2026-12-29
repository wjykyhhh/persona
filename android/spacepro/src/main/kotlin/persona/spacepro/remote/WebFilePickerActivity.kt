package persona.spacepro.remote

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.webkit.ValueCallback
import persona.spacepro.i18n.SpatialLocale

/**
 * Picks files for a page's `<input type="file">` through the system document picker, then closes. Spatial windows are
 * not Activities, so like [persona.spacepro.photo.PhotoCaptureActivity] this translucent Activity asks for them.
 * The page is always answered: with the chosen files, or with nothing when the picker is cancelled, missing or replaced
 * by a newer request, since a WebView opens no other chooser while one is unanswered. Whether PICO OS ships a document
 * picker is unverified.
 */
class WebFilePickerActivity : Activity() {
    private var answered = false

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(SpatialLocale.wrapBaseContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) return
        val types = intent.getStringArrayExtra(EXTRA_TYPES).orEmpty()
        val pick = Intent(Intent.ACTION_OPEN_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .setType(types.singleOrNull() ?: ANY_TYPE)
            .putExtra(Intent.EXTRA_ALLOW_MULTIPLE, intent.getBooleanExtra(EXTRA_MULTIPLE, false))
        if (types.size > 1) pick.putExtra(Intent.EXTRA_MIME_TYPES, types)
        try {
            startActivityForResult(pick, REQUEST_PICK)
        } catch (_: ActivityNotFoundException) {
            answer(null)
        }
    }

    @Deprecated("The platform Activity has no result contracts")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQUEST_PICK) return
        val files = if (resultCode == RESULT_OK) pickedFiles(data) else emptyList()
        // The page reads the files after this Activity is gone, and an ordinary grant ends with it.
        files.forEach { uri ->
            try {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: SecurityException) {
                // A provider that lends files for this visit only: the page can still try to read it.
            }
        }
        answer(files.toTypedArray().takeIf { it.isNotEmpty() })
    }

    override fun onDestroy() {
        if (isFinishing && !answered) answer(null)
        super.onDestroy()
    }

    private fun answer(files: Array<Uri>?) {
        answered = true
        deliver(intent.getLongExtra(EXTRA_REQUEST, 0L), files)
        finish()
    }

    companion object {
        private const val REQUEST_PICK = 1
        private const val EXTRA_REQUEST = "request"
        private const val EXTRA_TYPES = "types"
        private const val EXTRA_MULTIPLE = "multiple"
        private const val ANY_TYPE = "*/*"
        private const val KEPT_GRANTS = 100

        // Main thread only: WebChromeClient, Activity results and launch() all run there.
        private var latestRequest = 0L
        private var waiting: ValueCallback<Array<Uri>>? = null

        /** Opens the picker for one page request. False when it could not start; [callback] is then left to the WebView. */
        fun launch(context: Context, acceptTypes: Array<String>?, multiple: Boolean, callback: ValueCallback<Array<Uri>>): Boolean {
            deliver(latestRequest, null)
            releaseOldFiles(context)
            latestRequest += 1
            waiting = callback
            return try {
                context.startActivity(
                    Intent(context, WebFilePickerActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        .putExtra(EXTRA_REQUEST, latestRequest)
                        .putExtra(EXTRA_TYPES, mimeTypes(acceptTypes))
                        .putExtra(EXTRA_MULTIPLE, multiple),
                )
                true
            } catch (_: ActivityNotFoundException) {
                waiting = null
                false
            }
        }

        /** Answers the page once. An answer to a request that is no longer the current one is dropped. */
        internal fun deliver(request: Long, files: Array<Uri>?) {
            if (request != latestRequest) return
            waiting?.onReceiveValue(files)
            waiting = null
        }

        /** An `accept` list as MIME types. A list with a file extension accepts anything: the server checks the file. */
        internal fun mimeTypes(acceptTypes: Array<String>?): Array<String> {
            val types = acceptTypes.orEmpty().flatMap { it.split(',') }.map(String::trim).filter(String::isNotEmpty).distinct()
            return if (types.all { '/' in it }) types.toTypedArray() else emptyArray()
        }

        internal fun pickedFiles(data: Intent?): List<Uri> {
            val clip = data?.clipData
            val several = if (clip == null) emptyList() else (0 until clip.itemCount).mapNotNull { clip.getItemAt(it).uri }
            return several.ifEmpty { listOfNotNull(data?.data) }
        }

        // A draft can still hold files from an earlier pick, so only old grants go; Android caps how many an app may keep.
        private fun releaseOldFiles(context: Context) {
            val resolver = context.contentResolver
            resolver.persistedUriPermissions.sortedByDescending { it.persistedTime }.drop(KEPT_GRANTS).forEach { held ->
                try {
                    resolver.releasePersistableUriPermission(held.uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } catch (_: SecurityException) {
                    // Already gone.
                }
            }
        }
    }
}
