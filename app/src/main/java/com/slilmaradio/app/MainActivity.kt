package com.slilmaradio.app

import android.animation.ValueAnimator
import android.content.ComponentName
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.animation.LinearInterpolator
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture

class MainActivity : AppCompatActivity() {
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private lateinit var status: TextView
    private lateinit var playButton: TextView
    private lateinit var waveform: WaveformView
    private lateinit var cover: ImageView
    private val navy = Color.rgb(8, 15, 38)
    private val pink = Color.rgb(218, 0, 76)
    private val cyan = Color.rgb(39, 174, 220)
    private val pale = Color.rgb(220, 229, 245)

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            updatePlayerUi()
        }
        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_BUFFERING) status.text = "Conectando con la señal en vivo…"
            else if (playbackState == Player.STATE_READY && controller?.isPlaying == true) status.text = "TRANSMITIENDO EN VIVO"
            else if (playbackState == Player.STATE_IDLE) status.text = "Listos para escuchar"
        }
        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
            status.text = "No se pudo conectar. Intenta nuevamente."
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(8, 15, 38)
        window.navigationBarColor = Color.rgb(8, 15, 38)
        window.setBackgroundDrawable(GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(Color.rgb(8, 15, 38), Color.rgb(22, 24, 62), Color.rgb(12, 49, 77))
        ))
        buildScreen()
        connectPlayer()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun rounded(color: Int, radius: Float = 18f): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius.toInt()).toFloat()
        }

    private fun label(textValue: String, size: Float, color: Int, bold: Boolean = false): TextView =
        TextView(this).apply {
            text = textValue
            textSize = size
            setTextColor(color)
            gravity = Gravity.CENTER
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }

    private fun buildScreen() {
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(Color.TRANSPARENT)
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(22), dp(20), dp(22), dp(24))
            setBackgroundColor(Color.TRANSPARENT)
        }

        val topPill = TextView(this).apply {
            text = "SLILMA RADIO  •  ROSITA RACCN"
            textSize = 12f
            letterSpacing = 0.08f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(229, 231, 245))
            background = rounded(Color.rgb(37, 42, 69), 12f)
            setPadding(dp(18), dp(11), dp(18), dp(11))
        }
        root.addView(topPill, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(28) })

        val coverFrame = FrameLayout(this).apply {
            background = rounded(Color.rgb(25, 22, 52), 8f)
            elevation = dp(12).toFloat()
        }
        cover = ImageView(this).apply {
            setImageResource(R.drawable.slilma_logo)
            scaleType = ImageView.ScaleType.CENTER_CROP
            contentDescription = "Logotipo original de SLILMA RADIO"
        }
        coverFrame.addView(cover, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ))
        root.addView(coverFrame, LinearLayout.LayoutParams(dp(218), dp(218)).apply {
            bottomMargin = dp(22)
        })

        root.addView(label("SLILMA RADIO", 20f, Color.WHITE, true),
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(30)))
        root.addView(label("Tu compañía, tu música y tus mejores momentos", 13f, pale),
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(28)))

        waveform = WaveformView(this).apply {
            setPlaying(false)
        }
        root.addView(waveform, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(72)
        ).apply {
            topMargin = dp(22)
            bottomMargin = dp(14)
        })

        status = label("Preparando la emisora…", 13f, pale)
        root.addView(status, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(28)
        ).apply { bottomMargin = dp(12) })

        val controls = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            orientation = LinearLayout.HORIZONTAL
        }
        playButton = TextView(this).apply {
            text = "▶"
            textSize = 26f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = rounded(pink, 50f)
            elevation = dp(8).toFloat()
            setOnClickListener { togglePlayback() }
        }
        controls.addView(playButton, LinearLayout.LayoutParams(dp(76), dp(76)))
        root.addView(controls, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(88)
        ).apply { bottomMargin = dp(18) })

        val shareRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val whatsapp = smallButton("WhatsApp", Color.rgb(0, 145, 67)) {
            shareToWhatsApp()
        }
        val facebook = smallButton("Facebook", cyan) {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.facebook.com/artesslilma?locale=es_LA")))
        }
        shareRow.addView(whatsapp, LinearLayout.LayoutParams(0, dp(48), 1f).apply {
            marginEnd = dp(7)
        })
        shareRow.addView(facebook, LinearLayout.LayoutParams(0, dp(48), 1f).apply {
            marginStart = dp(7)
        })
        root.addView(shareRow, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ))

        root.addView(label("EN VIVO DESDE ROSITA • CARIBE NORTE", 10f, Color.rgb(157, 177, 207)),
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(42)))

        scroll.addView(root)
        setContentView(scroll)
    }

    private fun smallButton(textValue: String, color: Int, action: () -> Unit): TextView =
        TextView(this).apply {
            text = textValue
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = rounded(color, 14f)
            setOnClickListener { action() }
        }

    private fun shareToWhatsApp() {
        val shareText = "Escucha SLILMA RADIO en vivo: ${RadioService.RADIO_URL}"
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
            setPackage("com.whatsapp")
        }
        try { startActivity(send) } catch (_: Exception) {
            val chooser = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, shareText)
            }
            startActivity(Intent.createChooser(chooser, "Compartir SLILMA RADIO"))
        }
    }

    private fun connectPlayer() {
        val serviceIntent = Intent(this, RadioService::class.java)
        ContextCompat.startForegroundService(this, serviceIntent)
        val token = SessionToken(this, ComponentName(this, RadioService::class.java))
        controllerFuture = MediaController.Builder(this, token).buildAsync()
        controllerFuture?.addListener({
            try {
                controller = controllerFuture?.get()
                controller?.addListener(playerListener)
                updatePlayerUi()
                if (controller?.isPlaying == true) status.text = "TRANSMITIENDO EN VIVO"
                else status.text = "Listos para escuchar"
            } catch (_: Exception) {
                status.text = "No se pudo conectar con el reproductor."
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun togglePlayback() {
        val player = controller ?: return
        if (player.isPlaying) {
            player.pause()
        } else {
            player.prepare()
            player.play()
            status.text = "Conectando con la señal en vivo…"
        }
        updatePlayerUi()
    }

    private fun updatePlayerUi() {
        val playing = controller?.isPlaying == true
        playButton.text = if (playing) "Ⅱ" else "▶"
        waveform.setPlaying(playing)
        if (playing) status.text = "TRANSMITIENDO EN VIVO"
        else if (controller != null) status.text = "Transmisión en pausa"
    }

    override fun onDestroy() {
        controller?.removeListener(playerListener)
        waveform.stop()
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controller = null
        super.onDestroy()
    }
}

private class WaveformView(context: android.content.Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(224, 235, 250)
        strokeWidth = 2.2f * resources.displayMetrics.density
        strokeCap = Paint.Cap.ROUND
    }
    private var phase = 0f
    private var playing = false
    private var animator: ValueAnimator? = null
    private val bars = 76

    fun setPlaying(value: Boolean) {
        playing = value
        if (value) start() else stop()
        invalidate()
    }

    private fun start() {
        if (animator?.isRunning == true) return
        animator = ValueAnimator.ofFloat(0f, (Math.PI * 2).toFloat()).apply {
            duration = 1500
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener {
                phase = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    fun stop() {
        animator?.cancel()
        animator = null
        playing = false
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val centerY = height / 2f
        val step = width.toFloat() / (bars + 1)
        for (i in 0 until bars) {
            val x = step * (i + 1)
            val envelope = 0.22f + 0.78f * kotlin.math.abs(
                kotlin.math.sin(i * 0.19 + phase.toDouble() * if (playing) 1.0 else 0.0).toFloat()
            )
            val variation = 0.35f + 0.65f * kotlin.math.abs(kotlin.math.sin(i * 0.47).toFloat())
            val amplitude = (height.toFloat() * 0.43f * envelope * variation).coerceAtLeast(height.toFloat() * 0.035f)
            canvas.drawLine(x, centerY - amplitude, x, centerY + amplitude, paint)
        }
    }

    override fun onDetachedFromWindow() {
        stop()
        super.onDetachedFromWindow()
    }
}
