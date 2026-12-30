package app.chef.engine

import kotlinx.serialization.Serializable

@Serializable
enum class Status { PENDING, RUNNING, DONE }

/** Times are wall-clock milliseconds, so a session survives the app closing or the phone restarting. */
@Serializable
data class StepState(
    val status: Status = Status.PENDING,
    val startedAt: Long? = null,
    /** When the timer rings. Null for steps without a timer. */
    val endsAt: Long? = null,
)

@Serializable
data class CookSession(
    val recipeId: String,
    val servings: Int,
    val startedAt: Long,
    val states: Map<String, StepState> = emptyMap(),
) {
    fun state(stepId: String): StepState = states[stepId] ?: StepState()
    fun isDone(stepId: String) = state(stepId).status == Status.DONE
    fun isRunning(stepId: String) = state(stepId).status == Status.RUNNING
    fun isRinging(stepId: String, now: Long) =
        isRunning(stepId) && state(stepId).endsAt.let { it != null && it <= now }
}
