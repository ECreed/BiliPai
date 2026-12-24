package com.android.purebilibili.feature.video.state

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class VideoPlayerBufferPolicyTest {

    @Test
    fun videoBuffersBeyondObservedStallsFromTheStartOnEveryNetwork() {
        val policy = playerBufferPolicy
        assertEquals(700, policy.bufferForPlaybackMs)
        assertEquals(2_500, policy.bufferForPlaybackAfterRebufferMs)
        assertTrue(policy.minBufferMs > 7_643)
        assertTrue(policy.minBufferMs >= policy.bufferForPlaybackAfterRebufferMs)
        assertEquals(45_000, policy.maxBufferMs)
    }
}
