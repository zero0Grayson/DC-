package com.aistudio.nightpatrol

import com.aistudio.nightpatrol.game.FlappyGameSimulation
import com.aistudio.nightpatrol.game.GameConstants
import com.aistudio.nightpatrol.game.GamePhase
import com.aistudio.nightpatrol.model.Difficulty
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * Covers the rules the difficulty table and the run loop promise: the four difficulties keep
 * their tuned numbers, a tap starts the run and lifts the bird, gravity pulls it back down, the
 * frame delta is clamped, the obstacle spacing is shared by every difficulty, a seed replays the
 * same layout, and the game over phase freezes the run.
 */
class FlappyGameSimulationTest {
    @Test
    fun difficultyParametersMatchSpecExactly() {
        assertEquals(0.13f, Difficulty.EASY.gravity, 0.0001f)
        assertEquals(1.45f, Difficulty.EASY.obstacleSpeed, 0.0001f)
        assertEquals(225f, Difficulty.EASY.gapHeightPx, 0.0001f)
        assertEquals(-4.2f, Difficulty.EASY.flapForce, 0.0001f)

        assertEquals(0.15f, Difficulty.NORMAL.gravity, 0.0001f)
        assertEquals(1.70f, Difficulty.NORMAL.obstacleSpeed, 0.0001f)
        assertEquals(210f, Difficulty.NORMAL.gapHeightPx, 0.0001f)
        assertEquals(-4.4f, Difficulty.NORMAL.flapForce, 0.0001f)

        assertEquals(0.17f, Difficulty.MEDIUM.gravity, 0.0001f)
        assertEquals(1.90f, Difficulty.MEDIUM.obstacleSpeed, 0.0001f)
        assertEquals(195f, Difficulty.MEDIUM.gapHeightPx, 0.0001f)
        assertEquals(-4.6f, Difficulty.MEDIUM.flapForce, 0.0001f)

        assertEquals(0.19f, Difficulty.HARD.gravity, 0.0001f)
        assertEquals(2.15f, Difficulty.HARD.obstacleSpeed, 0.0001f)
        assertEquals(160f, Difficulty.HARD.gapHeightPx, 0.0001f)
        assertEquals(-4.8f, Difficulty.HARD.flapForce, 0.0001f)
    }

    @Test
    fun aFreshRunWaitsInTheReadyPhase() {
        val sim = FlappyGameSimulation(Difficulty.NORMAL)
        sim.reset(VIRTUAL_WIDTH)

        assertEquals(GamePhase.READY, sim.phase)
        assertEquals(0, sim.score)
    }

    @Test
    fun theFirstTapStartsTheRunAndLiftsTheBird() {
        val sim = FlappyGameSimulation(Difficulty.NORMAL)
        sim.reset(VIRTUAL_WIDTH)

        sim.onTap(VIRTUAL_WIDTH)

        assertEquals(GamePhase.PLAYING, sim.phase)
        assertEquals(Difficulty.NORMAL.flapForce, sim.velocityY, 0.0001f)
    }

    @Test
    fun gravityAddsTheDifficultyGravityEveryFrame() {
        val sim = FlappyGameSimulation(Difficulty.NORMAL)
        sim.reset(VIRTUAL_WIDTH)
        sim.onTap(VIRTUAL_WIDTH)
        val velocityBefore = sim.velocityY

        sim.step(GameConstants.FRAME_MS, VIRTUAL_WIDTH)

        assertEquals(velocityBefore + Difficulty.NORMAL.gravity, sim.velocityY, 0.001f)
    }

    @Test
    fun aHugeFrameDeltaIsClampedToTheMaximumFrameCount() {
        val sim = FlappyGameSimulation(Difficulty.NORMAL)
        sim.reset(VIRTUAL_WIDTH)
        sim.onTap(VIRTUAL_WIDTH)

        sim.step(10_000f, VIRTUAL_WIDTH)

        val expected =
            Difficulty.NORMAL.flapForce + Difficulty.NORMAL.gravity *
                GameConstants.MAX_DT_FRAMES
        assertEquals(expected, sim.velocityY, 0.0001f)
    }

    @Test
    fun aTinyFrameDeltaIsClampedToTheMinimumFrameCount() {
        val sim = FlappyGameSimulation(Difficulty.NORMAL)
        sim.reset(VIRTUAL_WIDTH)
        sim.onTap(VIRTUAL_WIDTH)

        sim.step(0.0001f, VIRTUAL_WIDTH)

        val expected =
            Difficulty.NORMAL.flapForce + Difficulty.NORMAL.gravity *
                GameConstants.MIN_DT_FRAMES
        assertEquals(expected, sim.velocityY, 0.0001f)
    }

    @Test
    fun theBackdropScrollsWhileWaitingToStart() {
        val sim = FlappyGameSimulation(Difficulty.NORMAL)
        sim.reset(VIRTUAL_WIDTH)

        val events = sim.step(GameConstants.FRAME_MS, VIRTUAL_WIDTH)

        assertFalse(events.scored)
        assertFalse(events.collided)
        assertEquals(GamePhase.READY, sim.phase)
        assertTrue(sim.pipes.isEmpty())
        assertEquals(
            Difficulty.NORMAL.obstacleSpeed * GameConstants.BACKGROUND_SCROLL_FACTOR,
            sim.bgScrollVirtualPx,
            0.001f,
        )
    }

    @Test
    fun pipeSpacingIsIdenticalAcrossAllDifficulties() {
        Difficulty.entries.forEach { difficulty ->
            val sim = FlappyGameSimulation(difficulty)
            sim.reset(VIRTUAL_WIDTH)
            sim.onTap(VIRTUAL_WIDTH)

            val spacing = sim.pipes[1].x - sim.pipes[0].x
            assertEquals(GameConstants.PIPE_SPAWN_SPACING, spacing, 0.01f)
        }
    }

    @Test
    fun `same seed and same inputs replay the same pipe layout`() {
        val first = FlappyGameSimulation(Difficulty.NORMAL, Random(2024))
        val second = FlappyGameSimulation(Difficulty.NORMAL, Random(2024))

        runScriptedFlight(first)
        runScriptedFlight(second)

        assertTrue(first.pipes.isNotEmpty())
        assertEquals(first.pipes.size, second.pipes.size)
        first.pipes.forEachIndexed { index, pipe ->
            val other = second.pipes[index]
            assertEquals(pipe.gapTopY, other.gapTopY, 0.0001f)
            assertEquals(pipe.gapBottomY, other.gapBottomY, 0.0001f)
        }
    }

    @Test
    fun pipesKeepAdvancingWhilePlaying() {
        val sim = FlappyGameSimulation(Difficulty.NORMAL)
        sim.reset(VIRTUAL_WIDTH)
        sim.onTap(VIRTUAL_WIDTH)
        val firstPipeX = sim.pipes.first().x

        sim.step(GameConstants.FRAME_MS, VIRTUAL_WIDTH)

        assertEquals(
            firstPipeX - Difficulty.NORMAL.obstacleSpeed,
            sim.pipes.first().x,
            0.001f,
        )
    }

    @Test
    fun fallingToTheFloorEndsTheRun() {
        val sim = FlappyGameSimulation(Difficulty.NORMAL)
        sim.reset(VIRTUAL_WIDTH)
        sim.onTap(VIRTUAL_WIDTH)

        var collided = false
        repeat(600) {
            if (sim.step(GameConstants.FRAME_MS, VIRTUAL_WIDTH).collided) collided = true
        }

        assertTrue(collided)
        assertEquals(GamePhase.GAME_OVER, sim.phase)
        assertTrue(sim.birdY + GameConstants.BIRD_HITBOX_HALF >= GameConstants.VIRTUAL_HEIGHT)
    }

    @Test
    fun `the game over phase freezes the pipes score and backdrop`() {
        val sim = FlappyGameSimulation(Difficulty.NORMAL)
        sim.reset(VIRTUAL_WIDTH)
        sim.onTap(VIRTUAL_WIDTH)
        var guard = 0
        while (sim.phase == GamePhase.PLAYING && guard++ < 2_000) {
            sim.step(GameConstants.FRAME_MS, VIRTUAL_WIDTH)
        }
        assertEquals(GamePhase.GAME_OVER, sim.phase)

        val frozenPipeX = sim.pipes.map { it.x }
        val frozenScroll = sim.bgScrollVirtualPx
        val frozenScore = sim.score

        val events = sim.step(GameConstants.FRAME_MS * 10f, VIRTUAL_WIDTH)

        assertFalse(events.scored)
        assertFalse(events.collided)
        assertEquals(frozenPipeX, sim.pipes.map { it.x })
        assertEquals(frozenScroll, sim.bgScrollVirtualPx, 0.0001f)
        assertEquals(frozenScore, sim.score)
    }

    @Test
    fun `after a crash the bird drops to the floor and rests there`() {
        // Gaps pinned to the top of the stage make the bird hit the lower pipe while it is still
        // far above the floor, which is where the death drop is longest.
        val sim = FlappyGameSimulation(Difficulty.NORMAL, topGapRandom)
        sim.reset(VIRTUAL_WIDTH)
        sim.onTap(VIRTUAL_WIDTH)

        var guard = 0
        while (sim.phase == GamePhase.PLAYING && guard++ < 2_000) {
            if (sim.birdY > HOVER_Y) sim.onTap(VIRTUAL_WIDTH)
            sim.step(GameConstants.FRAME_MS, VIRTUAL_WIDTH)
        }
        assertEquals(GamePhase.GAME_OVER, sim.phase)
        assertTrue(sim.birdY < GameConstants.BIRD_FLOOR_Y)

        repeat(240) { sim.step(GameConstants.FRAME_MS, VIRTUAL_WIDTH) }

        assertEquals(GameConstants.BIRD_FLOOR_Y, sim.birdY, 0.0001f)
        assertEquals(0f, sim.velocityY, 0.0001f)
        assertEquals(GameConstants.DEATH_TILT_DEGREES, sim.birdTiltDegrees, 0.0001f)

        // Once on the floor the bird stays put no matter how many more frames are stepped.
        repeat(60) { sim.step(GameConstants.FRAME_MS, VIRTUAL_WIDTH) }

        assertEquals(GameConstants.BIRD_FLOOR_Y, sim.birdY, 0.0001f)
        assertEquals(0f, sim.velocityY, 0.0001f)
    }

    @Test
    fun `flapping into the ceiling stops the bird instead of ending the run`() {
        val sim = FlappyGameSimulation(Difficulty.NORMAL)
        sim.reset(VIRTUAL_WIDTH)
        sim.onTap(VIRTUAL_WIDTH)

        // 100 frames is enough to reach the ceiling and still well short of the first pipe.
        var collided = false
        repeat(100) {
            sim.onTap(VIRTUAL_WIDTH)
            if (sim.step(GameConstants.FRAME_MS, VIRTUAL_WIDTH).collided) collided = true
        }

        assertFalse(collided)
        assertEquals(GamePhase.PLAYING, sim.phase)
        assertEquals(GameConstants.BIRD_HITBOX_HALF, sim.birdY, 0.0001f)
        assertEquals(0f, sim.velocityY, 0.0001f)
    }

    @Test
    fun `the nose drops as the bird falls and never passes the configured limit`() {
        val sim = FlappyGameSimulation(Difficulty.NORMAL)
        sim.reset(VIRTUAL_WIDTH)
        sim.onTap(VIRTUAL_WIDTH)

        assertEquals(GameConstants.FLAP_TILT_DEGREES, sim.birdTiltDegrees, 0.0001f)

        var lastTilt = sim.birdTiltDegrees
        var fell = false
        var guard = 0
        while (sim.phase == GamePhase.PLAYING && guard++ < 500) {
            sim.step(GameConstants.FRAME_MS, VIRTUAL_WIDTH)
            assertTrue(sim.birdTiltDegrees >= lastTilt - 0.0001f)
            assertTrue(sim.birdTiltDegrees <= GameConstants.FALLING_TILT_DEGREES + 0.0001f)
            if (sim.velocityY > 0f) fell = true
            lastTilt = sim.birdTiltDegrees
        }

        assertTrue(fell)
        assertTrue(lastTilt > GameConstants.FLAP_TILT_DEGREES)
    }

    @Test
    fun `fall speed never exceeds the terminal velocity`() {
        val sim = FlappyGameSimulation(Difficulty.EASY)
        sim.reset(VIRTUAL_WIDTH)
        sim.onTap(VIRTUAL_WIDTH)
        // Climb to the ceiling first so the following free fall is as long as possible.
        repeat(120) {
            sim.onTap(VIRTUAL_WIDTH)
            sim.step(GameConstants.FRAME_MS, VIRTUAL_WIDTH)
        }
        assertEquals(GamePhase.PLAYING, sim.phase)

        var fastestFall = 0f
        var guard = 0
        while (sim.phase == GamePhase.PLAYING && guard++ < 400) {
            sim.step(GameConstants.FRAME_MS, VIRTUAL_WIDTH)
            fastestFall = maxOf(fastestFall, sim.velocityY)
            assertTrue(sim.velocityY <= GameConstants.MAX_FALL_SPEED + 0.0001f)
        }

        assertEquals(GamePhase.GAME_OVER, sim.phase)
        assertTrue(fastestFall > 0f)
    }

    @Test
    fun `a simple autopilot can clear the course on every difficulty`() {
        Difficulty.entries.forEach { difficulty ->
            val sim = FlappyGameSimulation(difficulty, Random(AUTOPILOT_SEED))
            sim.reset(VIRTUAL_WIDTH)
            sim.onTap(VIRTUAL_WIDTH)

            // One clean flap lifts the bird about flapForce^2 / (2 * gravity) pixels, so holding
            // around the aim point means flapping when the fall has carried the bird half that
            // far below it: the resulting bounce then straddles the aim point.
            val riseHeight = difficulty.flapForce * difficulty.flapForce / (2f * difficulty.gravity)
            val holdOffset = riseHeight / 2f

            var frames = 0
            while (sim.phase == GamePhase.PLAYING &&
                sim.score < AUTOPILOT_TARGET_SCORE &&
                frames++ < AUTOPILOT_FRAME_BUDGET
            ) {
                val gapCenter = autopilotAim(sim, holdOffset)
                if (gapCenter != null && shouldAutopilotFlap(sim, gapCenter, holdOffset)) {
                    sim.onTap(VIRTUAL_WIDTH)
                }
                sim.step(GameConstants.FRAME_MS, VIRTUAL_WIDTH)
            }

            assertEquals(
                "${difficulty.id} run stalled, the course may be unreachable",
                AUTOPILOT_TARGET_SCORE,
                sim.score,
            )
        }
    }

    /**
     * Decides whether the autopilot should flap this frame.
     *
     * Far below the aim point it climbs as hard as it can by tapping whenever the lift has decayed
     * to [AUTOPILOT_CLIMB_RESET_SPEED]. Near the aim point it only flaps while falling, once the
     * fall has carried the bird past the aim point by [holdOffset].
     */
    private fun shouldAutopilotFlap(
        sim: FlappyGameSimulation,
        gapCenter: Float,
        holdOffset: Float,
    ): Boolean =
        if (sim.birdY - gapCenter > AUTOPILOT_CLIMB_DISTANCE) {
            sim.velocityY > AUTOPILOT_CLIMB_RESET_SPEED
        } else {
            // Predict one frame ahead so the bounce never overshoots the aim point.
            sim.velocityY >= 0f && sim.birdY + sim.velocityY > gapCenter + holdOffset
        }

    /**
     * Altitude the autopilot aims for: the gap of the first obstacle that is not fully behind the
     * bird yet. Once the bird is entering that pipe the aim leans toward the following gap, but
     * stays far enough from the pipe edges that the hold bounce cannot touch them. That head start
     * is what a careful player gets by looking one gap ahead.
     */
    private fun autopilotAim(
        sim: FlappyGameSimulation,
        holdOffset: Float,
    ): Float? {
        val index =
            sim.pipes.indexOfFirst {
                it.x + GameConstants.PIPE_WIDTH + GameConstants.BIRD_HITBOX_HALF > sim.birdX
            }
        if (index < 0) return null
        val upcoming = sim.pipes[index]
        val upcomingCenter = (upcoming.gapTopY + upcoming.gapBottomY) / 2f
        val nextCenter =
            sim.pipes.getOrNull(index + 1)?.let { (it.gapTopY + it.gapBottomY) / 2f }
                ?: return upcomingCenter
        val entering = upcoming.x < sim.birdX + GameConstants.BIRD_HITBOX_HALF
        if (!entering) return upcomingCenter

        val safeMargin = holdOffset + GameConstants.BIRD_HITBOX_HALF + AUTOPILOT_GAP_MARGIN
        val lowestAim = upcoming.gapTopY + safeMargin
        val highestAim = upcoming.gapBottomY - safeMargin
        return if (lowestAim <= highestAim) {
            nextCenter.coerceIn(lowestAim, highestAim)
        } else {
            upcomingCenter
        }
    }

    @Test
    fun resetPutsTheRunBackToReady() {
        val sim = FlappyGameSimulation(Difficulty.HARD)
        sim.reset(VIRTUAL_WIDTH)
        sim.onTap(VIRTUAL_WIDTH)
        repeat(600) { sim.step(GameConstants.FRAME_MS, VIRTUAL_WIDTH) }

        sim.reset(VIRTUAL_WIDTH)

        assertEquals(GamePhase.READY, sim.phase)
        assertEquals(0, sim.score)
        assertTrue(sim.pipes.isEmpty())
        assertEquals(0f, sim.velocityY, 0.0001f)
        assertEquals(0f, sim.birdTiltDegrees, 0.0001f)
        assertEquals(
            GameConstants.SCREEN_SHAKE_DURATION_MS,
            sim.shakeElapsedMs,
            0.0001f,
        )
    }

    private fun runScriptedFlight(sim: FlappyGameSimulation) {
        sim.reset(VIRTUAL_WIDTH)
        sim.onTap(VIRTUAL_WIDTH)
        repeat(240) { frame ->
            if (frame % 12 == 0 && sim.phase == GamePhase.PLAYING) {
                sim.onTap(VIRTUAL_WIDTH)
            }
            sim.step(GameConstants.FRAME_MS, VIRTUAL_WIDTH)
        }
    }

    /**
     * Pins every generated gap to the top of the stage. [Random.nextFloat] is derived from
     * [nextBits], so returning zero always yields the lowest gap centre.
     */
    private val topGapRandom =
        object : Random() {
            override fun nextBits(bitCount: Int): Int = 0
        }

    private companion object {
        const val VIRTUAL_WIDTH = GameConstants.VIRTUAL_WIDTH

        /** Altitude the scripted flight holds while waiting to hit the lower pipe. */
        const val HOVER_Y = 500f

        const val AUTOPILOT_SEED = 20240501
        const val AUTOPILOT_TARGET_SCORE = 30
        const val AUTOPILOT_FRAME_BUDGET = 60_000

        /** How far below the aim point the autopilot switches from holding to climbing hard. */
        const val AUTOPILOT_CLIMB_DISTANCE = 40f

        /** Vertical speed at which the climbing autopilot taps again. */
        const val AUTOPILOT_CLIMB_RESET_SPEED = -3f

        /** Extra clearance kept from pipe edges when leaning toward the following gap. */
        const val AUTOPILOT_GAP_MARGIN = 6f
    }
}
