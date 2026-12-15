package com.example.simplevideoplayer

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import android.widget.Toast
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.exoplayer.DefaultRenderersFactory

class PlayerActivity : Activity() {

    private var player: ExoPlayer? = null
    private lateinit var playerView: PlayerView
    private var position = 0L
    private var playWhenReady = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_player)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        playerView = findViewById(R.id.player_view)
        position = savedInstanceState?.getLong("pos") ?: 0L
        hideSystemUi()
    }

    override fun onStart() {
    super.onStart()
    val uri = intent?.data ?: return finish()
    val factory = DefaultRenderersFactory(this).setEnableDecoderFallback(true)
    player = ExoPlayer.Builder(this, factory).build().also { p ->
        playerView.player = p
        p.addListener(object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                Toast.makeText(this@PlayerActivity, "Error: ${error.errorCodeName}", Toast.LENGTH_LONG).show()
            }
            override fun onTracksChanged(tracks: Tracks) {
                val v = tracks.groups.firstOrNull { it.type == C.TRACK_TYPE_VIDEO }
                if (v != null && !v.isSupported) {
                    Toast.makeText(
                        this@PlayerActivity,
                        "Format video tidak didukung: ${v.getTrackFormat(0).sampleMimeType}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        })
        p.setMediaItem(MediaItem.fromUri(uri))
        p.seekTo(position)
        p.playWhenReady = playWhenReady
        p.prepare()
    }

    override fun onStop() {
        super.onStop()
        player?.let {
            position = it.currentPosition
            playWhenReady = it.playWhenReady
            it.release()
        }
        player = null
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong("pos", player?.currentPosition ?: position)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemUi()
    }

    @Suppress("DEPRECATION")
    private fun hideSystemUi() {
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
    }
}
