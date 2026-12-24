package com.android.purebilibili.feature.video.danmaku

import androidx.media3.common.Player
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DanmakuSyncPolicyTest {

    @Test
    fun isPlayingChange_resumesWithoutClearingLoadedTimeline() {
        assertEquals(
            DanmakuSyncAction.SoftResync,
            resolveDanmakuActionForIsPlayingChange(
                isPlayerPlaying = true,
                danmakuEnabled = true,
                hasData = true
            )
        )
    }

    @Test
    fun isPlayingChange_pausesWhenPlaybackStops() {
        assertEquals(
            DanmakuSyncAction.PauseOnly,
            resolveDanmakuActionForIsPlayingChange(
                isPlayerPlaying = false,
                danmakuEnabled = true,
                hasData = true
            )
        )
    }

    @Test
    fun bufferingHoldsVisibleItemsUntilThePlayingCallbackResumesTheClock() {
        assertEquals(DanmakuSyncAction.PauseOnly, resolveDanmakuActionForPlaybackState(Player.STATE_BUFFERING))
        assertFalse(shouldStartDanmakuOnDataReady(isPlaying = false, playWhenReady = true, isBuffering = true))
        assertEquals(DanmakuSyncAction.None, resolveDanmakuActionForPlaybackState(Player.STATE_READY))
    }

    @Test
    fun positionDiscontinuity_seekAlwaysForcesHardResync() {
        assertEquals(
            DanmakuSyncAction.HardResync,
            resolveDanmakuActionForPositionDiscontinuity(
                reason = Player.DISCONTINUITY_REASON_SEEK,
                hasData = true
            )
        )
    }

    @Test
    fun foregroundRecovery_preservesActiveRenderLayers() {
        assertEquals(
            DanmakuSyncAction.SoftResync,
            resolveDanmakuActionForForegroundRecovery(
                playWhenReady = true,
                isPlayerPlaying = false,
                playbackState = Player.STATE_READY,
                danmakuEnabled = true,
                hasData = true
            )
        )
    }

    @Test
    fun foregroundRecovery_staysIdleForPausedSession() {
        assertEquals(
            DanmakuSyncAction.None,
            resolveDanmakuActionForForegroundRecovery(
                playWhenReady = false,
                isPlayerPlaying = false,
                playbackState = Player.STATE_READY,
                danmakuEnabled = true,
                hasData = true
            )
        )
    }

    @Test
    fun foregroundRecovery_pausesEndedPlayback() {
        assertEquals(
            DanmakuSyncAction.PauseOnly,
            resolveDanmakuActionForForegroundRecovery(
                playWhenReady = false,
                isPlayerPlaying = false,
                playbackState = Player.STATE_ENDED,
                danmakuEnabled = true,
                hasData = true
            )
        )
    }

    @Test
    fun driftGuard_staysIdleOnNormalTickAndUsesNonClearingPeriodicCorrection() {
        assertEquals(
            DanmakuSyncAction.None,
            resolveDanmakuGuardAction(
                videoSpeed = 1.0f,
                tickCount = 1,
                danmakuEnabled = true,
                isPlaying = true,
                hasData = true
            )
        )

        assertEquals(
            DanmakuSyncAction.SoftResync,
            resolveDanmakuGuardAction(
                videoSpeed = 1.0f,
                tickCount = 6,
                danmakuEnabled = true,
                isPlaying = true,
                hasData = true
            )
        )
    }

    @Test
    fun explicitSeekSuppression_blocksImmediateFollowupResyncNearTargetPosition() {
        assertTrue(
            shouldSuppressFollowupDanmakuHardResync(
                positionMs = 10_220L,
                explicitSeekPositionMs = 10_000L,
                nowElapsedRealtimeMs = 5_900L,
                explicitSeekElapsedRealtimeMs = 5_000L
            )
        )
    }

    @Test
    fun explicitSeekSuppression_expiresAfterSuppressionWindow() {
        assertFalse(
            shouldSuppressFollowupDanmakuHardResync(
                positionMs = 10_220L,
                explicitSeekPositionMs = 10_000L,
                nowElapsedRealtimeMs = 6_600L,
                explicitSeekElapsedRealtimeMs = 5_000L
            )
        )
    }
}
