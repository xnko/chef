package app.chef.cook

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import app.chef.engine.Sighting
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLog
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], application = Application::class)
class LarderTest {
    private val context = RuntimeEnvironment.getApplication()
    private var seen: suspend (File) -> Sighting = { Sighting(setOf("eggs"), setOf("cheese")) }
    private val eyes = object : Eyes { override suspend fun look(photo: File) = seen(photo) }

    @Before fun showLog() { ShadowLog.stream = System.out }

    private fun larder() = Larder(context, lazyOf(eyes), CoroutineScope(SupervisorJob() + Dispatchers.Default))
    private fun photo() = File(context.cacheDir, "p${System.nanoTime()}.jpg").also { f ->
        f.outputStream().use { Bitmap.createBitmap(3000, 1500, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, 80, it) }
    }
    private fun Larder.settled() = runBlocking { withTimeout(20_000) { shelf.first { !it.busy } } }

    @Test fun `a photo adds sure finds and asks about the rest`() {
        var width = 0
        seen = { width = android.graphics.BitmapFactory.decodeFile(it.path).width; Sighting(setOf("eggs"), setOf("cheese")) }
        val larder = larder()
        larder.look(Uri.fromFile(photo()))
        val shelf = larder.settled()
        assertEquals(setOf("eggs"), shelf.have)
        assertEquals(setOf("cheese"), shelf.maybe)
        assertEquals(Look.DONE, shelf.photos.single().look)
        assertEquals(1024, width)
        larder.add("cheese")
        assertEquals(setOf("eggs", "cheese"), larder.shelf.value.have)
        assertTrue(larder.shelf.value.maybe.isEmpty())
    }

    @Test fun `several photos are looked at one by one and add up`() {
        var atOnce = 0
        val answers = ArrayDeque(listOf(setOf("eggs"), setOf("milk"), emptySet()))
        seen = { check(++atOnce == 1); kotlinx.coroutines.delay(50); atOnce--; Sighting(answers.removeFirst(), emptySet()) }
        val larder = larder()
        repeat(3) { larder.look(Uri.fromFile(photo())) }
        val shelf = larder.settled()
        assertEquals(setOf("eggs", "milk"), shelf.have)
        assertEquals(listOf(Look.DONE, Look.DONE, Look.NOTHING), shelf.photos.map { it.look }.sorted())
    }

    @Test fun `a model that doesn't run leaves the list alone`() {
        seen = { throw UnsatisfiedLinkError("no model on this phone") }
        val larder = larder()
        larder.add("eggs")
        larder.look(Uri.fromFile(photo()))
        assertEquals(Look.FAILED, larder.settled().photos.single().look)
        assertEquals(setOf("eggs"), larder.shelf.value.have)
        // The next photo still gets its turn.
        seen = { Sighting(setOf("milk"), emptySet()) }
        larder.look(Uri.fromFile(photo()))
        assertEquals(setOf("eggs", "milk"), larder.settled().have)
    }

    @Test fun `a broken file is reported`() {
        val larder = larder()
        larder.look(Uri.fromFile(File(context.cacheDir, "missing.jpg")))
        assertEquals(Look.FAILED, larder.settled().photos.single().look)
    }

    @Test fun `clearing while looking stays cleared and the shot is deleted`() {
        val hold = CompletableDeferred<Unit>()
        val looking = CompletableDeferred<Unit>()
        val done = CompletableDeferred<Unit>()
        seen = { looking.complete(Unit); hold.await(); Sighting(setOf("eggs"), emptySet()) }
        val larder = larder()
        val shot = photo()
        larder.look(Uri.fromFile(shot)) { shot.delete(); done.complete(Unit) }
        runBlocking { withTimeout(20_000) { looking.await(); larder.clear(); hold.complete(Unit); done.await() } }
        assertEquals(Shelf(), larder.shelf.value)
        assertFalse(shot.exists())
    }

    @Test fun `the list is still there after a restart`() {
        larder().apply { add("eggs"); add("milk"); remove("milk") }
        assertEquals(setOf("eggs"), larder().shelf.value.have)
    }
}
