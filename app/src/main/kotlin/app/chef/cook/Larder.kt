package app.chef.cook

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.util.Log
import androidx.core.content.edit
import app.chef.engine.Foods
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileNotFoundException
import java.nio.ByteBuffer
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.max
import kotlin.math.roundToInt

enum class Look { WAITING, LOOKING, DONE, NOTHING, FAILED }

data class Photo(val id: Int, val look: Look, val picture: Bitmap? = null)

data class Shelf(
    /** Foods the cook has. */
    val have: Set<String> = emptySet(),
    /** Foods a photo might show. The cook decides. */
    val maybe: Set<String> = emptySet(),
    val photos: List<Photo> = emptyList(),
) {
    val busy get() = photos.any { it.look == Look.WAITING || it.look == Look.LOOKING }
}

/** What the cook has at home: read from photos, corrected by hand, remembered until cleared. */
class Larder(private val context: Context, eyes: Lazy<Eyes>, private val scope: CoroutineScope) {
    // Loaded with the first photo: most of the time the app runs without the model.
    private val eyes by eyes
    private val prefs = context.getSharedPreferences("larder", Context.MODE_PRIVATE)
    private val _shelf = MutableStateFlow(Shelf(have = stored("have"), maybe = stored("maybe")))
    private val turn = Mutex()
    private val ids = AtomicInteger()
    private var resting: Job? = null

    val shelf: StateFlow<Shelf> = _shelf.asStateFlow()

    fun add(food: String) = change { it.copy(have = it.have + food, maybe = it.maybe - food) }
    fun remove(food: String) = change { it.copy(have = it.have - food) }
    fun dismiss(food: String) = change { it.copy(maybe = it.maybe - food) }
    fun clear() = change { Shelf() }

    /** Looks at a photo in the background. The result survives turning the phone or leaving the screen. */
    fun look(uri: Uri, forget: () -> Unit = {}) {
        val id = ids.incrementAndGet()
        change { it.copy(photos = it.photos + Photo(id, Look.WAITING)) }
        scope.launch {
            turn.withLock {
                resting?.cancel()
                val small = File(context.cacheDir, "look-$id.jpg")
                try {
                    if (_shelf.value.photos.any { it.id == id }) {
                        val picture = withContext(Dispatchers.IO) { shrink(uri, small) }
                        mark(id) { it.copy(look = Look.LOOKING, picture = picture) }
                        val seen = eyes.look(small)
                        change { s ->
                            // Cleared while looking: the answer is no longer wanted.
                            if (s.photos.none { it.id == id }) return@change s
                            val have = s.have + seen.sure
                            val look = if (seen.sure.isEmpty() && seen.unsure.isEmpty()) Look.NOTHING else Look.DONE
                            s.copy(have, s.maybe + seen.unsure - have, s.photos.map { if (it.id == id) it.copy(look = look) else it })
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    // Includes a missing native library on phones the model doesn't support.
                    Log.e("Chef", "Could not look at the photo", e)
                    mark(id) { it.copy(look = Look.FAILED) }
                } finally {
                    small.delete()
                    forget()
                }
                resting = scope.launch {
                    delay(KEEP_READY_MS)
                    turn.withLock { eyes.rest() }
                }
            }
        }
    }

    private fun mark(id: Int, action: (Photo) -> Photo) =
        change { s -> s.copy(photos = s.photos.map { if (it.id == id) action(it) else it }) }

    private fun change(action: (Shelf) -> Shelf) {
        _shelf.update(action)
        val now = _shelf.value
        prefs.edit { putStringSet("have", now.have); putStringSet("maybe", now.maybe) }
    }

    private fun stored(key: String) = prefs.getStringSet(key, null).orEmpty().filter { it in Foods.names }.toSet()

    /** Turns the photo the right way up, saves a small copy for the model and returns a thumbnail. */
    private fun shrink(uri: Uri, to: File): Bitmap {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: throw FileNotFoundException("$uri")
        val full = ImageDecoder.decodeBitmap(ImageDecoder.createSource(ByteBuffer.wrap(bytes))) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val scale = MODEL_SIDE / max(info.size.width, info.size.height)
            if (scale < 1) decoder.setTargetSize((info.size.width * scale).roundToInt().coerceAtLeast(1), (info.size.height * scale).roundToInt().coerceAtLeast(1))
        }
        to.outputStream().use { full.compress(Bitmap.CompressFormat.JPEG, 92, it) }
        val scale = (THUMB_SIDE / max(full.width, full.height)).coerceAtMost(1f)
        return Bitmap.createScaledBitmap(full, (full.width * scale).roundToInt().coerceAtLeast(1), (full.height * scale).roundToInt().coerceAtLeast(1), true)
    }

    private companion object {
        const val MODEL_SIDE = 1024f
        const val THUMB_SIDE = 360f
        const val KEEP_READY_MS = 45_000L
    }
}
