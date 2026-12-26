package com.example.lyricpad.audio

import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer

data class AudioEditResult(
    val fileName: String,
    val durationMs: Long,
    val waveformSamples: List<Int>
)

class AudioEditorEngine(
    private val audioFileStore: AudioFileStore
) {

    suspend fun trimTake(
        draftId: String,
        sourceFileName: String,
        sourceDurationMs: Long,
        sourceWaveform: List<Int>,
        startFraction: Float,
        endFraction: Float
    ): Result<AudioEditResult> = withContext(Dispatchers.IO) {
        runCatching {
            val sourceFile = audioFileStore.getAudioFile(sourceFileName)
            require(sourceFile.exists()) { "Audio file missing" }

            val totalMs = probeDurationMs(sourceFile, sourceDurationMs).coerceAtLeast(500L)
            val (startMs, endMs) = computeTrimBounds(totalMs, startFraction, endFraction)
            require(endMs - startMs >= 300L) { "Selection too short to trim" }

            val outName = "draft_${draftId}_trim_${System.currentTimeMillis()}.m4a"
            val outFile = audioFileStore.getRecordingDestination(outName)

            val success = muxSegments(
                sourceFile = sourceFile,
                destFile = outFile,
                segmentsUs = listOf((startMs * 1000L) to (endMs * 1000L))
            )
            if (!success || !outFile.exists() || outFile.length() == 0L) {
                outFile.delete()
                error("Could not trim this audio format")
            }

            val actualDuration = probeDurationMs(outFile, endMs - startMs)
            val newWave = sliceWaveformForTrim(sourceWaveform, startFraction, endFraction)
            AudioEditResult(outName, actualDuration, newWave)
        }
    }

    suspend fun cutMiddleFromTake(
        draftId: String,
        sourceFileName: String,
        sourceDurationMs: Long,
        sourceWaveform: List<Int>,
        cutStartFraction: Float,
        cutEndFraction: Float
    ): Result<AudioEditResult> = withContext(Dispatchers.IO) {
        runCatching {
            val sourceFile = audioFileStore.getAudioFile(sourceFileName)
            require(sourceFile.exists()) { "Audio file missing" }

            val totalMs = probeDurationMs(sourceFile, sourceDurationMs).coerceAtLeast(500L)
            val (cutStartMs, cutEndMs) = computeTrimBounds(totalMs, cutStartFraction, cutEndFraction)
            val remainingMs = totalMs - (cutEndMs - cutStartMs)
            require(remainingMs >= 400L) { "Cannot cut the entire clip" }

            val segments = buildList {
                if (cutStartMs > 120L) add(0L to (cutStartMs * 1000L))
                if (totalMs - cutEndMs > 120L) add((cutEndMs * 1000L) to (totalMs * 1000L))
            }
            require(segments.isNotEmpty()) { "Nothing left after cut" }

            val outName = "draft_${draftId}_cut_${System.currentTimeMillis()}.m4a"
            val outFile = audioFileStore.getRecordingDestination(outName)

            val success = muxSegments(
                sourceFile = sourceFile,
                destFile = outFile,
                segmentsUs = segments
            )
            if (!success || !outFile.exists() || outFile.length() == 0L) {
                outFile.delete()
                error("Could not cut this audio clip")
            }

            val actualDuration = probeDurationMs(outFile, remainingMs)
            val newWave = sliceWaveformForCut(sourceWaveform, cutStartFraction, cutEndFraction)
            AudioEditResult(outName, actualDuration, newWave)
        }
    }

    private fun muxSegments(
        sourceFile: File,
        destFile: File,
        segmentsUs: List<Pair<Long, Long>>
    ): Boolean {
        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        return try {
            extractor.setDataSource(sourceFile.absolutePath)
            var audioTrackIndex = -1
            var audioFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    audioFormat = fmt
                    break
                }
            }
            if (audioTrackIndex < 0 || audioFormat == null) return false

            extractor.selectTrack(audioTrackIndex)
            muxer = MediaMuxer(destFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val dstTrack = muxer.addTrack(audioFormat)
            muxer.start()

            val buffer = ByteBuffer.allocate(256 * 1024)
            val info = android.media.MediaCodec.BufferInfo()
            var timelineOffsetUs = 0L

            for ((segStartUs, segEndUs) in segmentsUs) {
                extractor.seekTo(segStartUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
                var firstPtsInSeg = -1L
                var lastWrittenPtsUs = timelineOffsetUs

                while (true) {
                    info.offset = 0
                    info.size = extractor.readSampleData(buffer, 0)
                    if (info.size < 0) break

                    val sampleTimeUs = extractor.sampleTime
                    if (sampleTimeUs > segEndUs) break

                    if (sampleTimeUs >= segStartUs) {
                        if (firstPtsInSeg < 0L) {
                            firstPtsInSeg = sampleTimeUs
                        }
                        val outPts = (timelineOffsetUs + (sampleTimeUs - firstPtsInSeg)).coerceAtLeast(lastWrittenPtsUs + 1L)
                        info.presentationTimeUs = outPts
                        @Suppress("DEPRECATION")
                        info.flags = extractor.sampleFlags
                        muxer.writeSampleData(dstTrack, buffer, info)
                        lastWrittenPtsUs = outPts
                    }
                    extractor.advance()
                }
                timelineOffsetUs = lastWrittenPtsUs + 23_220L // ~1 AAC frame gap
            }
            true
        } catch (_: Exception) {
            false
        } finally {
            runCatching { muxer?.stop() }
            runCatching { muxer?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun probeDurationMs(file: File, fallbackMs: Long): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
                ?.takeIf { it > 0L } ?: fallbackMs
        } catch (_: Exception) {
            fallbackMs
        } finally {
            runCatching { retriever.release() }
        }
    }

    companion object {
        fun computeTrimBounds(totalMs: Long, startFraction: Float, endFraction: Float): Pair<Long, Long> {
            val s = startFraction.coerceIn(0f, 0.96f)
            val e = endFraction.coerceIn((s + 0.04f).coerceAtMost(1f), 1f)
            return (totalMs * s).toLong() to (totalMs * e).toLong()
        }

        fun sliceWaveformForTrim(samples: List<Int>, startFraction: Float, endFraction: Float, targetBars: Int = 48): List<Int> {
            if (samples.isEmpty()) return List(targetBars) { 24 }
            val sIdx = (samples.size * startFraction.coerceIn(0f, 0.95f)).toInt().coerceIn(0, samples.lastIndex)
            val eIdx = (samples.size * endFraction.coerceIn(0.05f, 1f)).toInt().coerceIn(sIdx + 1, samples.size)
            return VoiceMemoRecorder.downsampleWaveform(samples.subList(sIdx, eIdx), targetBars)
        }

        fun sliceWaveformForCut(samples: List<Int>, cutStartFraction: Float, cutEndFraction: Float, targetBars: Int = 48): List<Int> {
            if (samples.isEmpty()) return List(targetBars) { 24 }
            val sIdx = (samples.size * cutStartFraction.coerceIn(0f, 0.95f)).toInt().coerceIn(0, samples.lastIndex)
            val eIdx = (samples.size * cutEndFraction.coerceIn(0.05f, 1f)).toInt().coerceIn(sIdx + 1, samples.size)
            val kept = samples.take(sIdx) + samples.drop(eIdx)
            return VoiceMemoRecorder.downsampleWaveform(kept.ifEmpty { listOf(20) }, targetBars)
        }
    }
}
