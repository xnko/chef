package app.chef.cook

import android.content.Context
import android.util.Log
import app.chef.engine.Foods
import app.chef.engine.Sighting
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Content
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.SamplerConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** Something that can tell which foods are in a photo. */
interface Eyes {
    suspend fun look(photo: File): Sighting

    /** Frees the memory. The next [look] takes a few seconds longer. */
    suspend fun rest() {}
}

/**
 * The vision model, which comes with the app and runs on the phone.
 * Not safe to use from two coroutines at once: [Looker] takes photos one by one.
 */
class Vision(private val context: Context) : Eyes {
    private var engine: Engine? = null

    override suspend fun look(photo: File): Sighting = withContext(Dispatchers.IO) {
        val started = System.nanoTime()
        val open = engine ?: load().also { engine = it }
        val loaded = System.nanoTime()
        val said = StringBuilder()
        open.createConversation(CONFIG).use { talk ->
            // The model likes to describe the scene after its list. Stopping it there saves a quarter of the time.
            talk.sendMessageStream(Contents.of(Content.ImageFile(photo.path), Content.Text(QUESTION)))
                .takeWhile { said.append(it.toString()); !Foods.isListOver(said.toString()) }
                .collect()
        }
        Log.i("Chef", "Looked at a photo: load ${(loaded - started) / 1_000_000} ms, answer ${(System.nanoTime() - loaded) / 1_000_000} ms")
        Foods.read(said.toString())
    }

    override suspend fun rest() = withContext(Dispatchers.IO) {
        engine?.close()
        engine = null
    }

    private fun load(): Engine {
        val config = EngineConfig(modelFile().path, Backend.CPU(), visionBackend = Backend.CPU(), cacheDir = context.cacheDir.path)
        val fresh = Engine(config)
        try {
            fresh.initialize()
        } catch (e: Throwable) {
            fresh.close()
            throw e
        }
        return fresh
    }

    /** The model library needs a real file, so the model is copied out of the app the first time. */
    private fun modelFile(): File {
        val file = File(context.filesDir, MODEL)
        val size = context.assets.openFd(MODEL).use { it.length }
        if (file.length() == size) return file
        val part = File(file.path + ".part")
        context.assets.open(MODEL).use { from -> part.outputStream().use { from.copyTo(it, 1 shl 20) } }
        Files.move(part.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
        return file
    }

    private companion object {
        const val MODEL = "vision.litertlm"

        // Asking for "only a list" sends this model into endless repeats. This wording was the most reliable.
        const val QUESTION = "List the food items in this photo."
        val CONFIG = ConversationConfig(
            samplerConfig = SamplerConfig(topK = 1, topP = 1.0, temperature = 0.0),
            maxOutputToken = 160,
        )
    }
}
