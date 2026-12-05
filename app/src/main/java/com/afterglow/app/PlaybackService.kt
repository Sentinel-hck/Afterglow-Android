@file:OptIn(androidx.media3.common.util.UnstableApi::class)

package com.afterglow.app

import android.net.Uri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import java.io.IOException

/**
 * Arka planda çalma, bildirim ve kilit ekranı kontrolleri burada.
 * Şarkılar "ytdl:<videoId>" adresiyle gelir; çalma anında yt-dlp ile gerçek adrese çevrilir.
 */
class PlaybackService : MediaSessionService() {
    private var session: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        val appCtx = applicationContext
        val resolver = ResolvingDataSource.Resolver { spec ->
            if (spec.uri.scheme == "ytdl") {
                try {
                    val s = Yt.stream(appCtx, spec.uri.schemeSpecificPart)
                    spec.buildUpon().setUri(Uri.parse(s.url)).setHttpRequestHeaders(s.headers).build()
                } catch (e: Exception) {
                    throw IOException("Akış alınamadı: " + e.message)
                }
            } else {
                spec
            }
        }
        val http = DefaultHttpDataSource.Factory()
            .setConnectTimeoutMs(15000)
            .setReadTimeoutMs(15000)
            .setAllowCrossProtocolRedirects(true)
        val player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(ResolvingDataSource.Factory(http, resolver)))
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                true
            )
            .setHandleAudioBecomingNoisy(true)
            .build()

        val callback = object : MediaSession.Callback {
            override fun onAddMediaItems(
                mediaSession: MediaSession,
                controller: MediaSession.ControllerInfo,
                mediaItems: MutableList<MediaItem>
            ): ListenableFuture<MutableList<MediaItem>> {
                val updated = mediaItems.map {
                    it.buildUpon().setUri("ytdl:" + it.mediaId).build()
                }.toMutableList()
                return Futures.immediateFuture(updated)
            }
        }
        session = MediaSession.Builder(this, player).setCallback(callback).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onDestroy() {
        session?.run {
            player.release()
            release()
        }
        session = null
        super.onDestroy()
    }
}
