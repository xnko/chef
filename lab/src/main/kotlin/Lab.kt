import app.chef.engine.Foods
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Content
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.LogSeverity
import com.google.ai.edge.litertlm.NoRepeatNgramConfig
import com.google.ai.edge.litertlm.RepetitionPenaltyConfig
import com.google.ai.edge.litertlm.ResponseFormat
import com.google.ai.edge.litertlm.SamplerConfig
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.runBlocking
import java.io.File

/** Usage: model cacheFolder plain|stop|penalty|ngram|fixed promptFile photo... */
fun main(args: Array<String>) {
    val (model, cache, mode, prompt) = args
    Engine.setNativeMinLogSeverity(LogSeverity.FATAL)
    val names = Foods.pickable.joinToString("|") { it.name }
    val fixed = if (mode == "fixed") ResponseFormat.regex("($names)(, ($names)){0,14}") else null
    val penalty = if (mode == "penalty" || mode == "fixed") RepetitionPenaltyConfig(1.15f) else null
    val ngram = if (mode == "ngram") NoRepeatNgramConfig(4) else null
    val config = ConversationConfig(
        samplerConfig = SamplerConfig(topK = 1, topP = 1.0, temperature = 0.0),
        maxOutputToken = 160,
        enableResponseFormat = fixed != null,
    )
    val text = File(prompt).readText().trim()
    println("##### $mode: $text")
    Engine(EngineConfig(model, Backend.CPU(), visionBackend = Backend.CPU(), cacheDir = cache)).use { engine ->
        engine.initialize()
        for (photo in args.drop(4)) {
            val start = System.nanoTime()
            val answer = if (mode == "stop") engine.createConversation(config).use { c ->
                runBlocking {
                    val said = StringBuilder()
                    c.sendMessageStream(Contents.of(Content.ImageFile(photo), Content.Text(text)))
                        .takeWhile { said.append(it.toString()); !Foods.isListOver(said.toString()) }.collect()
                    said.toString()
                }
            } else engine.createConversation(config).use {
                it.sendMessage(
                    Contents.of(Content.ImageFile(photo), Content.Text(text)),
                    repetitionPenaltyConfig = penalty, noRepeatNgramConfig = ngram, responseFormat = fixed,
                ).toString()
            }
            val seen = Foods.read(answer)
            println("[${File(photo).name} ${(System.nanoTime() - start) / 1_000_000} ms] SURE ${seen.sure} UNSURE ${seen.unsure}")
            println("      ${answer.replace("\n", " / ").take(330)}")
        }
    }
}
