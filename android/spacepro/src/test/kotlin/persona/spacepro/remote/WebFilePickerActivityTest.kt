package persona.spacepro.remote

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.ValueCallback
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class WebFilePickerActivityTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val photo = Uri.parse("content://files/photo.png")
    private val notes = Uri.parse("content://files/notes.txt")

    private class Answers : ValueCallback<Array<Uri>> {
        val all = mutableListOf<List<Uri>?>()
        override fun onReceiveValue(value: Array<Uri>?) { all += value?.toList() }
    }

    private fun open(answers: Answers, accept: Array<String>? = null, multiple: Boolean = false) =
        Robolectric.buildActivity(
            WebFilePickerActivity::class.java,
            run {
                assertTrue(WebFilePickerActivity.launch(context, accept, multiple, answers))
                shadowOf(context as android.app.Application).nextStartedActivity
            },
        ).create()

    @Test
    fun acceptListsBecomeMimeTypes() {
        assertArrayEquals(emptyArray<String>(), WebFilePickerActivity.mimeTypes(null))
        assertArrayEquals(emptyArray<String>(), WebFilePickerActivity.mimeTypes(arrayOf("")))
        assertArrayEquals(arrayOf("image/*"), WebFilePickerActivity.mimeTypes(arrayOf("image/*")))
        assertArrayEquals(arrayOf("image/png", "text/plain"), WebFilePickerActivity.mimeTypes(arrayOf("image/png, text/plain")))
        // A bare extension has no reliable MIME type here, so nothing is filtered out.
        assertArrayEquals(emptyArray<String>(), WebFilePickerActivity.mimeTypes(arrayOf(".json", "application/json")))
    }

    @Test
    fun answersThePageWithEveryPickedFile() {
        val answers = Answers()
        val activity = open(answers, multiple = true).get()
        val asked = shadowOf(activity).nextStartedActivityForResult
        assertEquals(Intent.ACTION_OPEN_DOCUMENT, asked.intent.action)
        assertTrue(asked.intent.getBooleanExtra(Intent.EXTRA_ALLOW_MULTIPLE, false))

        val clip = ClipData.newRawUri("", photo).apply { addItem(ClipData.Item(notes)) }
        shadowOf(activity).receiveResult(asked.intent, Activity.RESULT_OK, Intent().apply { clipData = clip })

        assertEquals(listOf<List<Uri>?>(listOf(photo, notes)), answers.all)
        assertTrue(activity.isFinishing)
    }

    @Test
    fun aCancelledPickerAnswersNothingOnce() {
        val answers = Answers()
        val controller = open(answers)
        val activity = controller.get()
        shadowOf(activity).receiveResult(shadowOf(activity).nextStartedActivityForResult.intent, Activity.RESULT_CANCELED, null)
        controller.destroy()
        assertEquals(1, answers.all.size)
        assertNull(answers.all.single())
    }

    @Test
    fun aNewerRequestAnswersTheOlderOneAndIsNotAnsweredByIt() {
        val first = Answers()
        val second = Answers()
        val older = open(first).get()
        assertTrue(WebFilePickerActivity.launch(context, null, false, second))
        assertEquals(listOf<List<Uri>?>(null), first.all)

        shadowOf(older).receiveResult(
            shadowOf(older).nextStartedActivityForResult.intent,
            Activity.RESULT_OK,
            Intent().setData(photo),
        )
        assertEquals(1, first.all.size)
        assertTrue(second.all.isEmpty())
    }
}
