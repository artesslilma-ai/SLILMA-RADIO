package com.slilmaradio.app

import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import java.util.concurrent.ExecutionException

class MainActivity : AppCompatActivity() {
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private lateinit var status: TextView
    private lateinit var playButton: Button
    private lateinit var pulse: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(7, 21, 45)
        window.navigationBarColor = android.graphics.Color.rgb(7, 21, 45)
        buildScreen()
        connectPlayer()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 36, 28, 36)
            setBackgroundColor(android.graphics.Color.rgb(7, 21, 45))
        }

        val live = TextView(this).apply {
            text = "●  TRANSMISIÓN EN VIVO"
            textSize = 13f
            setTextColor(android.graphics.Color.rgb(255, 100, 120))
            gravity = Gravity.CENTER
        }
        val title = TextView(this).apply {
            text = "SLILMA RADIO"
            textSize = 34f
            gravity = Gravity.CENTER
            setTextColor(android.graphics.Color.WHITE)
            setPadding(0, 24, 0, 8)
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        val subtitle = TextView(this).apply {
            text = "ROSITA RACCN\nTu compañía, tu música y tus mejores momentos."
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(android.graphics.Color.rgb(190, 215, 238))
        }
        pulse = TextView(this).apply {
            text = "♫   ♪   ♫   ♪   ♫"
            textSize = 36f
            gravity = Gravity.CENTER
            setTextColor(android.graphics.Color.rgb(66, 214, 232))
            setPadding(0, 42, 0, 24)
        }
        status = TextView(this).apply {
            text = "Preparando la emisora…"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(android.graphics.Color.rgb(190, 215, 238))
            setPadding(0, 0, 0, 20)
        }
        playButton = Button(this).apply {
            text = "ESCUCHAR EN VIVO"
            isEnabled = false
            setOnClickListener { togglePlayback() }
        }
        val whatsapp = Button(this).apply {
            text = "COMPARTIR POR WHATSAPP"
            setOnClickListener {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, "Escucha SLILMA RADIO en vivo: ${RadioService.RADIO_URL}")
                    setPackage("com.whatsapp")
                }
                try { startActivity(send) } catch (_: Exception) {
                    startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "Escucha SLILMA RADIO en vivo: ${RadioService.RADIO_URL}")
                    }, "Compartir SLILMA RADIO"))
                }
            }
        }
        val facebook = Button(this).apply {
            text = "FACEBOOK"
            setOnClickListener {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.facebook.com/artesslilma?locale=es_LA")))
            }
        }

        listOf(live, title, subtitle, pulse, status, playButton, whatsapp, facebook).forEach {
            root.addView(it, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 12 })
        }
        setContentView(root)
    }

    private fun connectPlayer() {
        val serviceIntent = Intent(this, RadioService::class.java)
        ContextCompat.startForegroundService(this, serviceIntent)
        val token = SessionToken(this, ComponentName(this, RadioService::class.java))
        controllerFuture = MediaController.Builder(this, token).buildAsync()
        controllerFuture?.addListener({
            try {
                controller = controllerFuture?.get()
                playButton.isEnabled = true
                status.text = "Listos para transmitir"
                updateButton()
            } catch (_: ExecutionException) {
                status.text = "No se pudo conectar con el reproductor."
            } catch (_: Exception) {
                status.text = "No se pudo iniciar la emisora."
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun togglePlayback() {
        val player = controller ?: return
        if (player.isPlaying) {
            player.pause()
            status.text = "Transmisión pausada"
        } else {
            player.prepare()
            player.play()
            status.text = "Conectando con SLILMA RADIO…"
        }
        updateButton()
    }

    private fun updateButton() {
        playButton.text = if (controller?.isPlaying == true) "PAUSAR TRANSMISIÓN" else "ESCUCHAR EN VIVO"
        pulse.text = if (controller?.isPlaying == true) "♫  ♪  ♫  ♪  ♫" else "♫     ♪     ♫"
    }

    override fun onStart() {
        super.onStart()
        controller?.let { updateButton() }
    }

    override fun onDestroy() {
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controller = null
        super.onDestroy()
    }
}
