package com.android.purebilibili.feature.video.viewmodel

import androidx.media3.common.Player
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PlaybackStallRecoveryPolicyTest {

    @Test
    fun `stalled playback switches to the next untried CDN`() {
        val decision = resolvePlaybackStallRecoveryDecision(
            playbackState = Player.STATE_BUFFERING,
            playWhenReady = true,
            firstFrameRendered = true,
            bufferAdvanced = false,
            currentCdnIndex = 0,
            cdnCandidateCount = 3,
            attemptedCdnIndexes = setOf(0),
            adaptiveVideoTrackCount = 0
        )

        assertTrue(decision.shouldSwitchCdn)
        assertEquals(1, decision.nextCdnIndex)
    }

    @Test
    fun `each CDN candidate is selected at most once`() {
        val decision = resolvePlaybackStallRecoveryDecision(
            playbackState = Player.STATE_BUFFERING,
            playWhenReady = true,
            firstFrameRendered = true,
            bufferAdvanced = false,
            currentCdnIndex = 1,
            cdnCandidateCount = 3,
            attemptedCdnIndexes = setOf(0, 1),
            adaptiveVideoTrackCount = 0
        )

        assertEquals(2, decision.nextCdnIndex)
        assertFalse(
            resolvePlaybackStallRecoveryDecision(
                playbackState = Player.STATE_BUFFERING,
                playWhenReady = true,
                firstFrameRendered = true,
                bufferAdvanced = false,
                currentCdnIndex = 2,
                cdnCandidateCount = 3,
                attemptedCdnIndexes = setOf(0, 1, 2),
                adaptiveVideoTrackCount = 0
            ).shouldSwitchCdn
        )
    }

    @Test
    fun `ready paused ended or still loading playback does not switch CDN`() {
        val common = { state: Int, playWhenReady: Boolean, bufferAdvanced: Boolean ->
            resolvePlaybackStallRecoveryDecision(
                playbackState = state,
                playWhenReady = playWhenReady,
                firstFrameRendered = true,
                bufferAdvanced = bufferAdvanced,
                currentCdnIndex = 0,
                cdnCandidateCount = 2,
                attemptedCdnIndexes = setOf(0),
                adaptiveVideoTrackCount = 0
            )
        }

        assertFalse(common(Player.STATE_READY, true, false).shouldSwitchCdn)
        assertFalse(common(Player.STATE_BUFFERING, false, false).shouldSwitchCdn)
        assertFalse(common(Player.STATE_ENDED, true, false).shouldSwitchCdn)
        assertFalse(common(Player.STATE_BUFFERING, true, true).shouldSwitchCdn)
    }

    @Test
    fun `first frame and an alternate CDN are required`() {
        assertFalse(
            resolvePlaybackStallRecoveryDecision(
                playbackState = Player.STATE_BUFFERING,
                playWhenReady = true,
                firstFrameRendered = false,
                bufferAdvanced = false,
                currentCdnIndex = 0,
                cdnCandidateCount = 2,
                attemptedCdnIndexes = setOf(0),
                adaptiveVideoTrackCount = 0
            ).shouldSwitchCdn
        )
        assertFalse(
            resolvePlaybackStallRecoveryDecision(
                playbackState = Player.STATE_BUFFERING,
                playWhenReady = true,
                firstFrameRendered = true,
                bufferAdvanced = false,
                currentCdnIndex = 0,
                cdnCandidateCount = 1,
                attemptedCdnIndexes = setOf(0),
                adaptiveVideoTrackCount = 0
            ).shouldSwitchCdn
        )
    }

    @Test
    fun `multi track AUTO remains with Media3 but highest only AUTO can switch CDN`() {
        val adaptive = resolvePlaybackStallRecoveryDecision(
            playbackState = Player.STATE_BUFFERING,
            playWhenReady = true,
            firstFrameRendered = true,
            bufferAdvanced = false,
            currentCdnIndex = 0,
            cdnCandidateCount = 2,
            attemptedCdnIndexes = setOf(0),
            adaptiveVideoTrackCount = 2
        )
        val singleTrack = resolvePlaybackStallRecoveryDecision(
            playbackState = Player.STATE_BUFFERING,
            playWhenReady = true,
            firstFrameRendered = true,
            bufferAdvanced = false,
            currentCdnIndex = 0,
            cdnCandidateCount = 2,
            attemptedCdnIndexes = setOf(0),
            adaptiveVideoTrackCount = 1
        )

        assertFalse(adaptive.shouldSwitchCdn)
        assertEquals(1, singleTrack.nextCdnIndex)
    }
}
