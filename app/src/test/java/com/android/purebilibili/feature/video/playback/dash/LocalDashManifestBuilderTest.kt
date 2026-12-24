package com.android.purebilibili.feature.video.playback.dash

import kotlin.test.assertEquals
import com.android.purebilibili.data.model.response.DashAudio
import com.android.purebilibili.data.model.response.DashVideo
import com.android.purebilibili.data.model.response.SegmentBase
import kotlin.test.Test
import kotlin.test.assertTrue

class LocalDashManifestBuilderTest {

    @Test
    fun `build manifests multiple representations and adaptation sets`() {
        val manifest = buildLocalDashManifest(
            durationMs = 123_456L,
            minBufferTimeMs = 1_500L,
            videoTracks = listOf(
                DashVideo(
                    id = 80,
                    baseUrl = "https://example.com/video-1080.m4s",
                    bandwidth = 8_000_000,
                    mimeType = "video/mp4",
                    codecs = "hev1",
                    width = 1920,
                    height = 1080,
                    frameRate = "60",
                    segmentBase = SegmentBase(
                        initialization = "0-999",
                        indexRange = "1000-1999"
                    )
                ),
                DashVideo(
                    id = 64,
                    baseUrl = "https://example.com/video-720.m4s",
                    bandwidth = 4_000_000,
                    mimeType = "video/mp4",
                    codecs = "avc1",
                    width = 1280,
                    height = 720,
                    frameRate = "30",
                    segmentBase = SegmentBase(
                        initialization = "0-888",
                        indexRange = "889-1777"
                    )
                )
            ),
            audioTracks = listOf(
                DashAudio(
                    id = 30280,
                    baseUrl = "https://example.com/audio.m4s",
                    bandwidth = 192_000,
                    mimeType = "audio/mp4",
                    codecs = "mp4a.40.2",
                    segmentBase = SegmentBase(
                        initialization = "0-555",
                        indexRange = "556-999"
                    )
                )
            )
        )

        assertTrue(manifest.contains("<MPD"))
        assertTrue(manifest.contains("mediaPresentationDuration=\"PT123.456S\""))
        assertTrue(manifest.contains("minBufferTime=\"PT1.500S\""))
        assertTrue(manifest.contains("Representation id=\"80\""))
        assertTrue(manifest.contains("Representation id=\"64\""))
        assertTrue(manifest.contains("Representation id=\"30280\""))
        assertTrue(manifest.contains("<BaseURL>https://example.com/video-1080.m4s</BaseURL>"))
        assertTrue(manifest.contains("<Initialization range=\"0-999\"/>"))
        assertTrue(manifest.contains("indexRange=\"1000-1999\""))
    }

    @Test
    fun `build manifest uses valid backup url for dash segment base requests`() {
        val manifest = buildLocalDashManifest(
            durationMs = 60_000L,
            minBufferTimeMs = 1_500L,
            videoTracks = listOf(
                DashVideo(
                    id = 80,
                    baseUrl = "",
                    backupUrl = listOf("https://backup.example.com/video-1080.m4s"),
                    bandwidth = 8_000_000,
                    mimeType = "video/mp4",
                    codecs = "hev1",
                    width = 1920,
                    height = 1080,
                    frameRate = "60",
                    segmentBase = SegmentBase(
                        initialization = "0-999",
                        indexRange = "1000-1999"
                    )
                )
            ),
            audioTracks = emptyList()
        )

        assertTrue(manifest.contains("<BaseURL>https://backup.example.com/video-1080.m4s</BaseURL>"))
        assertTrue(manifest.contains("<SegmentBase indexRange=\"1000-1999\">"))
        assertTrue(manifest.contains("<Initialization range=\"0-999\"/>"))
    }

    @Test
    fun pinned4kManifestKeepsSignedVideoMirrorsAndChoosesAudioIndependently() {
        val video = DashVideo(
            id = 120, codecs = "hvc1", width = 3840, height = 2160,
            baseUrl = "https://node.bilivideo.com:4483/4k.m4s",
            backupUrl = listOf(
                "https://first.example/4k.m4s?sig=a%2Bb&n=1",
                "https://first.example/4k.m4s?sig=duplicate",
                "https://second.example/4k.m4s",
                "https://cache.example/4k.m4s?os=bcache"
            )
        )
        val audio = DashAudio(
            id = 30280, baseUrl = "https://edge.mountaintoys.cn/audio.m4s",
            backupUrl = listOf("https://audio.example/audio.m4s")
        )
        val manifest = buildLocalDashManifest(60_000L, 1_500L, listOf(video), listOf(audio))
        assertTrue(manifest.contains("""<Representation id="120" """))
        assertEquals(
            listOf(
                """<BaseURL dvb:priority="1">https://first.example/4k.m4s?sig=a%2Bb&amp;n=1</BaseURL>""",
                """<BaseURL dvb:priority="2">https://second.example/4k.m4s</BaseURL>""",
                "<BaseURL>https://audio.example/audio.m4s</BaseURL>"
            ),
            manifest.lineSequence().map { it.trim() }.filter { it.startsWith("<BaseURL") }.toList()
        )
    }
}
