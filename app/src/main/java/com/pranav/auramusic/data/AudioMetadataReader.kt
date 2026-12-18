package com.pranav.auramusic.data

import android.content.Context
import android.media.AudioFormat
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

object AudioMetadataReader {

    suspend fun readTechInfo(context: Context, song: Song): AudioTechInfo = withContext(Dispatchers.IO) {
        val ext = song.filePath.substringAfterLast('.', "").uppercase(Locale.US).ifBlank { "AUDIO" }
        var codec = ext
        var bitDepth: String? = null
        var bitrateKbps: Int? = null
        var sampleRateKhz: String? = null

        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(context, song.contentUri, null)
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    codec = mimeToCodecName(mime, ext)
                    if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                        val hz = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        if (hz > 0) {
                            sampleRateKhz = if (hz % 1000 == 0) {
                                "${hz / 1000}"
                            } else {
                                String.format(Locale.US, "%.1f", hz / 1000.0)
                            }
                        }
                    }
                    if (format.containsKey(MediaFormat.KEY_BIT_RATE)) {
                        val bps = format.getInteger(MediaFormat.KEY_BIT_RATE)
                        if (bps > 0) bitrateKbps = bps / 1000
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
                        format.containsKey(MediaFormat.KEY_PCM_ENCODING)
                    ) {
                        bitDepth = when (format.getInteger(MediaFormat.KEY_PCM_ENCODING)) {
                            AudioFormat.ENCODING_PCM_8BIT -> "8-bit"
                            AudioFormat.ENCODING_PCM_16BIT -> "16-bit"
                            AudioFormat.ENCODING_PCM_FLOAT -> "32-bit"
                            else -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                when (format.getInteger(MediaFormat.KEY_PCM_ENCODING)) {
                                    AudioFormat.ENCODING_PCM_24BIT_PACKED -> "24-bit"
                                    AudioFormat.ENCODING_PCM_32BIT -> "32-bit"
                                    else -> null
                                }
                            } else null
                        }
                    }
                    break
                }
            }
        } catch (_: Exception) {
        } finally {
            runCatching { extractor.release() }
        }

        if (bitrateKbps == null || bitrateKbps == 0) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, song.contentUri)
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)
                    ?.toIntOrNull()
                    ?.takeIf { it > 0 }
                    ?.let { bitrateKbps = it / 1000 }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && bitDepth == null) {
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITS_PER_SAMPLE)
                        ?.toIntOrNull()
                        ?.takeIf { it > 0 }
                        ?.let { bitDepth = "$it-bit" }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && sampleRateKhz == null) {
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)
                        ?.toIntOrNull()
                        ?.takeIf { it > 0 }
                        ?.let { hz ->
                            sampleRateKhz = if (hz % 1000 == 0) "${hz / 1000}" else String.format(Locale.US, "%.1f", hz / 1000.0)
                        }
                }
            } catch (_: Exception) {
            } finally {
                runCatching { retriever.release() }
            }
        }

        if ((bitrateKbps == null || bitrateKbps == 0) && song.durationMs > 1000L && song.filePath.isNotBlank()) {
            val file = File(song.filePath)
            if (file.exists() && file.length() > 0L) {
                bitrateKbps = ((file.length() * 8.0) / song.durationMs).toInt().takeIf { it > 0 }
            }
        }

        if (bitDepth == null && codec in setOf("FLAC", "ALAC", "WAV")) {
            bitDepth = if ((bitrateKbps ?: 0) > 1200) "24-bit" else "16-bit"
        }

        AudioTechInfo(
            codec = codec,
            bitDepth = bitDepth,
            bitrateKbps = bitrateKbps,
            sampleRateKhz = sampleRateKhz,
        )
    }

    suspend fun loadLyricsForSong(song: Song): String? = withContext(Dispatchers.IO) {
        if (song.filePath.isBlank()) return@withContext null
        runCatching {
            val audioFile = File(song.filePath)
            val baseName = audioFile.nameWithoutExtension
            val parent = audioFile.parentFile ?: return@runCatching null
            val timestampRegex = Regex("\\[[0-9:.]+\\]")
            val lrcFile = File(parent, "$baseName.lrc")
            if (lrcFile.exists() && lrcFile.canRead()) {
                val raw = lrcFile.readText(Charsets.UTF_8)
                val cleaned = raw.lines()
                    .map { line -> line.replace(timestampRegex, "").trim() }
                    .filter {
                        it.isNotEmpty() &&
                            !it.startsWith("[ar:") &&
                            !it.startsWith("[ti:") &&
                            !it.startsWith("[al:") &&
                            !it.startsWith("[by:")
                    }
                    .joinToString("\n")
                if (cleaned.isNotBlank()) return@runCatching cleaned
            }
            val txtFile = File(parent, "$baseName.txt")
            if (txtFile.exists() && txtFile.canRead()) {
                val text = txtFile.readText(Charsets.UTF_8).trim()
                if (text.isNotBlank()) return@runCatching text
            }
            null
        }.getOrNull()
    }

    private fun mimeToCodecName(mime: String, fallbackExt: String): String = when (mime.lowercase(Locale.US)) {
        "audio/flac" -> "FLAC"
        "audio/mpeg" -> "MP3"
        "audio/mp4a-latm" -> if (fallbackExt == "M4A") "AAC / M4A" else "AAC"
        "audio/ogg", "audio/vorbis" -> "OGG"
        "audio/opus" -> "OPUS"
        "audio/raw", "audio/wav", "audio/x-wav" -> "WAV"
        "audio/alac" -> "ALAC"
        else -> fallbackExt
    }
}
