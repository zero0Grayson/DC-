package com.aistudio.nightpatrol.game

import com.aistudio.nightpatrol.model.Difficulty
import kotlin.random.Random

enum class GamePhase {
    READY,
    PLAYING,
    GAME_OVER,
}

/**
 * One obstacle pair in the stage.
 *
 * Immutable on purpose: [FlappyGameSimulation] swaps entries out instead of mutating them, so a
 * snapshot can be handed to the renderer without the frame-wide state being mutated underneath it.
 */
data class PipePair(
    val id: Long,
    val x: Float,
    val gapTopY: Float,
    val gapBottomY: Float,
    val scored: Boolean = false,
)

/**
 * Fixed parameters of the virtual playfield.
 *
 * The simulation works in a coordinate space of [VIRTUAL_WIDTH] x [VIRTUAL_HEIGHT]; the renderer
 * scales that space to the real surface so the game plays identically on every screen size.
 */
object GameConstants {
    const val VIRTUAL_WIDTH = 360f
    const val VIRTUAL_HEIGHT = 640f

    /** Duration of one frame at 60 Hz, used to normalise per-frame physics. */
    const val FRAME_MS = 16.666666f

    /** Clamp for the per-frame delta so a stalled frame cannot teleport the bird. */
    const val MIN_DT_FRAMES = 0.05f
    const val MAX_DT_FRAMES = 2.5f

    const val PIPE_WIDTH = 64f
    const val PIPE_SPAWN_SPACING = 210f

    /** Distance between the right screen edge and a newly spawned pipe. */
    const val PIPE_SPAWN_AHEAD_DISTANCE = 80f

    /** Extra distance the very first pipe starts beyond the right edge. */
    const val PIPE_FIRST_OFFSET = 60f

    /** How far past the left edge a pipe travels before it is recycled. */
    const val PIPE_OFFSCREEN_MARGIN = 16f

    /** Height the character bitmap is drawn at, in virtual units. */
    const val BIRD_DRAW_SIZE = 54f
    const val BIRD_HITBOX_HALF = 14f

    /** Y of the bird's centre while it rests on the bottom edge of the stage. */
    const val BIRD_FLOOR_Y = VIRTUAL_HEIGHT - BIRD_HITBOX_HALF

    /**
     * Extra gravity factor applied after a crash. The stronger pull makes the bird drop to the
     * floor quickly instead of floating where it hit.
     */
    const val DEATH_FALL_GRAVITY_MULTIPLIER = 3.5f

    /** Terminal fall speed in virtual units per 60 Hz frame, shared by live play and the crash. */
    const val MAX_FALL_SPEED = 12f

    // --- Bird pitch -------------------------------------------------------------------------
    // Pitching lives in the simulation rather than the renderer: it has to advance with the
    // simulation clock so it stays frame-rate independent, and keeping it here makes it testable.
    // Positive degrees point the nose down.

    /** Pitch right after a flap, i.e. the strongest nose-up the sprite ever shows. */
    const val FLAP_TILT_DEGREES = -28f

    /** Pitch at terminal fall speed. */
    const val FALLING_TILT_DEGREES = 78f

    /** Pitch the bird settles on once the run is over. */
    const val DEATH_TILT_DEGREES = 90f

    /** Pitch speed in degrees per 60 Hz frame while flying (~144°/s). */
    const val TILT_DEGREES_PER_FRAME = 2.4f

    /** Faster pitch once the bird is already dropping into its death pose. */
    const val DEATH_TILT_DEGREES_PER_FRAME = 5.5f

    const val GAP_MARGIN_TOP = 84f
    const val GAP_MARGIN_BOTTOM = 84f
    const val SCREEN_SHAKE_DURATION_MS = 260f

    /** The background scrolls at this fraction of the obstacle speed. */
    const val BACKGROUND_SCROLL_FACTOR = 0.45f
}

/**
 * Frame-rate independent rules of a single run. The simulation owns no Android types, so it can be
 * driven from a unit test or from the Compose frame loop alike.
 *
 * @param random source of gap positions; injectable so tests can pin the obstacle layout.
 */
class FlappyGameSimulation(
    val difficulty: Difficulty,
    private val random: Random = Random.Default,
) {
    var phase: GamePhase = GamePhase.READY
        private set

    var score: Int = 0
        private set

    var birdX: Float = 100f
        private set

    var birdY: Float = GameConstants.VIRTUAL_HEIGHT * SPAWN_HEIGHT_RATIO
        private set

    var velocityY: Float = 0f
        private set

    /** Sprite pitch in degrees, positive = nose down. Purely visual, but advanced per step. */
    var birdTiltDegrees: Float = 0f
        private set

    var bgScrollVirtualPx: Float = 0f
        private set

    var shakeElapsedMs: Float = GameConstants.SCREEN_SHAKE_DURATION_MS
        private set

    private var nextPipeId: Long = 1L

    private val mutablePipes = mutableListOf<PipePair>()

    /**
     * Largest vertical jump between consecutive gap centres this difficulty may generate.
     *
     * A player who re-flaps every [COMFORT_TAP_INTERVAL_FRAMES] frames climbs at
     * `|flapForce| - gravity * interval / 2` per frame. Spread over the flight between two pipe
     * centres that gives the reachable distance; the generated layout keeps well inside it so no
     * transition is ever a pixel-perfect demand.
     */
    private val maxGapCenterDelta: Float =
        run {
            val framesBetweenPipes = GameConstants.PIPE_SPAWN_SPACING / difficulty.obstacleSpeed
            val climbPerFrame =
                -difficulty.flapForce -
                    difficulty.gravity * COMFORT_TAP_INTERVAL_FRAMES / 2f
            framesBetweenPipes * climbPerFrame * GAP_DELTA_SAFETY_FACTOR
        }

    /** Active obstacles, ordered from leftmost to rightmost. */
    val pipes: List<PipePair> get() = mutablePipes

    fun reset(virtualWidth: Float) {
        phase = GamePhase.READY
        score = 0
        birdX = (virtualWidth * BIRD_START_WIDTH_RATIO).coerceIn(BIRD_START_MIN_X, BIRD_START_MAX_X)
        birdY = GameConstants.VIRTUAL_HEIGHT * SPAWN_HEIGHT_RATIO
        velocityY = 0f
        birdTiltDegrees = 0f
        mutablePipes.clear()
        shakeElapsedMs = GameConstants.SCREEN_SHAKE_DURATION_MS
    }

    fun onTap(virtualWidth: Float): TapOutcome =
        when (phase) {
            GamePhase.READY -> {
                phase = GamePhase.PLAYING
                velocityY = difficulty.flapForce
                birdTiltDegrees = GameConstants.FLAP_TILT_DEGREES
                spawnInitialPipes(virtualWidth)
                TapOutcome.FLAPPED
            }

            GamePhase.PLAYING -> {
                velocityY = difficulty.flapForce
                birdTiltDegrees = GameConstants.FLAP_TILT_DEGREES
                TapOutcome.FLAPPED
            }

            GamePhase.GAME_OVER -> {
                TapOutcome.IGNORED
            }
        }

    private fun spawnInitialPipes(virtualWidth: Float) {
        mutablePipes.clear()
        val firstX = virtualWidth + GameConstants.PIPE_FIRST_OFFSET
        mutablePipes.add(createPipeAt(firstX))
        mutablePipes.add(createPipeAt(firstX + GameConstants.PIPE_SPAWN_SPACING))
    }

    private fun createPipeAt(x: Float): PipePair {
        val gap = difficulty.gapHeightPx
        val minCenter = GameConstants.GAP_MARGIN_TOP + gap / 2f
        val maxCenter = GameConstants.VIRTUAL_HEIGHT - GameConstants.GAP_MARGIN_BOTTOM - gap / 2f
        var center =
            if (maxCenter > minCenter) {
                minCenter + random.nextFloat() * (maxCenter - minCenter)
            } else {
                GameConstants.VIRTUAL_HEIGHT / 2f
            }
        // Keep the step from the previous gap inside comfortable reach (see [maxGapCenterDelta]).
        val previousCenter =
            mutablePipes.lastOrNull()?.let { (it.gapTopY + it.gapBottomY) / 2f }
        if (previousCenter != null) {
            center =
                center
                    .coerceIn(
                        previousCenter - maxGapCenterDelta,
                        previousCenter + maxGapCenterDelta,
                    ).coerceIn(minCenter, maxCenter)
        }
        return PipePair(
            id = nextPipeId++,
            x = x,
            gapTopY = center - gap / 2f,
            gapBottomY = center + gap / 2f,
        )
    }

    fun step(
        dtMs: Float,
        virtualWidth: Float,
    ): StepEvents {
        val dtFrames =
            (dtMs / GameConstants.FRAME_MS).coerceIn(
                GameConstants.MIN_DT_FRAMES,
                GameConstants.MAX_DT_FRAMES,
            )
        var scoredNow = false
        var collidedNow = false

        if (shakeElapsedMs < GameConstants.SCREEN_SHAKE_DURATION_MS) {
            shakeElapsedMs =
                (shakeElapsedMs + dtMs)
                    .coerceAtMost(GameConstants.SCREEN_SHAKE_DURATION_MS)
        }

        when (phase) {
            GamePhase.READY -> {
                bgScrollVirtualPx += backgroundScrollStep(dtFrames)
            }

            GamePhase.PLAYING -> {
                bgScrollVirtualPx += backgroundScrollStep(dtFrames)
                velocityY =
                    (velocityY + difficulty.gravity * dtFrames)
                        .coerceAtMost(GameConstants.MAX_FALL_SPEED)
                birdY += velocityY * dtFrames
                // The top edge is a wall, not a hazard: a run only ends on a pipe or the floor,
                // so panicked tapping cannot kill the player against the ceiling.
                if (birdY < GameConstants.BIRD_HITBOX_HALF) {
                    birdY = GameConstants.BIRD_HITBOX_HALF
                    if (velocityY < 0f) velocityY = 0f
                }
                birdTiltDegrees = pitchTowards(birdTiltDegrees, velocityY, dtFrames)

                scoredNow = advancePipes(dtFrames)
                trimAndSpawnPipes(virtualWidth)

                if (checkCollision()) {
                    phase = GamePhase.GAME_OVER
                    // Keep the bird inside the stage so the crash pose never clips off-screen.
                    birdY =
                        birdY.coerceIn(
                            GameConstants.BIRD_HITBOX_HALF,
                            GameConstants.BIRD_FLOOR_Y,
                        )
                    shakeElapsedMs = 0f
                    collidedNow = true
                }
            }

            GamePhase.GAME_OVER -> {
                // Pipes, score and backdrop stay frozen; only the bird keeps moving so it drops
                // to the floor and comes to rest there.
                if (birdY < GameConstants.BIRD_FLOOR_Y) {
                    velocityY =
                        (
                            velocityY +
                                difficulty.gravity *
                                GameConstants.DEATH_FALL_GRAVITY_MULTIPLIER * dtFrames
                        ).coerceAtMost(GameConstants.MAX_FALL_SPEED)
                    birdY = (birdY + velocityY * dtFrames).coerceAtMost(GameConstants.BIRD_FLOOR_Y)
                }
                if (birdY >= GameConstants.BIRD_FLOOR_Y) {
                    birdY = GameConstants.BIRD_FLOOR_Y
                    velocityY = 0f
                }
                birdTiltDegrees =
                    moveTowards(
                        current = birdTiltDegrees,
                        target = GameConstants.DEATH_TILT_DEGREES,
                        maxDelta = GameConstants.DEATH_TILT_DEGREES_PER_FRAME * dtFrames,
                    )
            }
        }

        return StepEvents(scored = scoredNow, collided = collidedNow)
    }

    private fun backgroundScrollStep(dtFrames: Float): Float =
        difficulty.obstacleSpeed * GameConstants.BACKGROUND_SCROLL_FACTOR * dtFrames

    /**
     * Rotates the sprite toward the pitch that matches the current vertical speed: full nose-up
     * while climbing, easing to nose-down as the fall approaches [GameConstants.MAX_FALL_SPEED].
     * Rotation itself is rate limited so a flap snaps the nose up instead of teleporting it.
     */
    private fun pitchTowards(
        current: Float,
        velocityY: Float,
        dtFrames: Float,
    ): Float {
        val target =
            if (velocityY <= 0f) {
                GameConstants.FLAP_TILT_DEGREES
            } else {
                val fall = (velocityY / GameConstants.MAX_FALL_SPEED).coerceIn(0f, 1f)
                GameConstants.FLAP_TILT_DEGREES +
                    (GameConstants.FALLING_TILT_DEGREES - GameConstants.FLAP_TILT_DEGREES) * fall
            }
        return moveTowards(
            current = current,
            target = target,
            maxDelta = GameConstants.TILT_DEGREES_PER_FRAME * dtFrames,
        )
    }

    /** Moves [current] toward [target] by at most [maxDelta]. */
    private fun moveTowards(
        current: Float,
        target: Float,
        maxDelta: Float,
    ): Float =
        when {
            current < target -> (current + maxDelta).coerceAtMost(target)
            current > target -> (current - maxDelta).coerceAtLeast(target)
            else -> target
        }

    /** Moves every pipe left and returns whether the bird just cleared one of them. */
    private fun advancePipes(dtFrames: Float): Boolean {
        val step = difficulty.obstacleSpeed * dtFrames
        var scoredNow = false
        for (index in mutablePipes.indices) {
            val moved = mutablePipes[index].let { it.copy(x = it.x - step) }
            val justCleared =
                !moved.scored &&
                    moved.x + GameConstants.PIPE_WIDTH / 2f < birdX
            if (justCleared) {
                mutablePipes[index] = moved.copy(scored = true)
                score += 1
                scoredNow = true
            } else {
                mutablePipes[index] = moved
            }
        }
        return scoredNow
    }

    /** Drops pipes that have left the stage and keeps the upcoming pipe topped up. */
    private fun trimAndSpawnPipes(virtualWidth: Float) {
        while (mutablePipes.isNotEmpty() &&
            mutablePipes.first().x + GameConstants.PIPE_WIDTH <
            -GameConstants.PIPE_OFFSCREEN_MARGIN
        ) {
            mutablePipes.removeAt(0)
        }
        val lastX =
            mutablePipes.lastOrNull()?.x
                ?: (virtualWidth + GameConstants.PIPE_FIRST_OFFSET)
        if (lastX < virtualWidth + GameConstants.PIPE_SPAWN_AHEAD_DISTANCE) {
            mutablePipes.add(createPipeAt(lastX + GameConstants.PIPE_SPAWN_SPACING))
        }
    }

    private fun checkCollision(): Boolean {
        val radius = GameConstants.BIRD_HITBOX_HALF
        val left = birdX - radius
        val right = birdX + radius
        val top = birdY - radius
        val bottom = birdY + radius

        // Only the floor is lethal; the ceiling is handled as a clamp in [step].
        if (bottom >= GameConstants.VIRTUAL_HEIGHT) return true

        return mutablePipes.any { pipe ->
            val overlapsHorizontally =
                right > pipe.x && left < pipe.x + GameConstants.PIPE_WIDTH
            overlapsHorizontally && (top < pipe.gapTopY || bottom > pipe.gapBottomY)
        }
    }

    private companion object {
        const val BIRD_START_WIDTH_RATIO = 0.28f
        const val BIRD_START_MIN_X = 72f
        const val BIRD_START_MAX_X = 140f
        const val SPAWN_HEIGHT_RATIO = 0.45f

        /** Tap interval a casual player sustains, in 60 Hz frames (five taps per second). */
        const val COMFORT_TAP_INTERVAL_FRAMES = 12f

        /**
         * Fraction of the reachable climb a generated gap transition may ask for. It stays well
         * under the limit so a bird finishing its previous bounce still has time to dive into the
         * next gap; the autopilot test in FlappyGameSimulationTest guards this margin.
         */
        const val GAP_DELTA_SAFETY_FACTOR = 0.55f
    }
}

enum class TapOutcome {
    FLAPPED,
    IGNORED,
}

data class StepEvents(
    val scored: Boolean,
    val collided: Boolean,
)
