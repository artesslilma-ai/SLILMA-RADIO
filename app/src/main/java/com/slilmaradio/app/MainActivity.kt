package com.slilmaradio.app

import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.ImageView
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

    private val navy = Color.rgb(25, 43, 78)
    private val pink = Color.rgb(218, 0, 76)
    private val cyan = Color.rgb(39, 174, 220)
    private val green = Color.rgb(0, 145, 67)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(45, 31, 82)
        window.navigationBarColor = Color.rgb(25, 43, 78)
        buildScreen()
        connectPlayer()
    }

    private fun rounded(color: Int, radius: Float = 16f): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius * resources.displayMetrics.density
        }

    private fun styleButton(button: Button, color: Int) {
        button.background = rounded(color, 14f)
        button.setTextColor(Color.WHITE)
        button.textSize = 15f
        button.typeface = Typeface.DEFAULT_BOLD
        button.isAllCaps = false
        button.minimumHeight = (54 * resources.displayMetrics.density).toInt()
        button.stateListAnimator = null
        button.setPadding(16, 8, 16, 8)
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(26, 24, 26, 24)
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(55, 28, 83), Color.rgb(25, 43, 78), Color.rgb(17, 66, 100))
            )
        }

        val logo = ImageView(this).apply {
            setImageResource(R.drawable.slilma_logo)
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            contentDescription = "Logotipo de Slilma Radio Rosita RACCN"
        }
        root.addView(logo, LinearLayout.LayoutParams(
            (238 * resources.displayMetrics.density).toInt(),
            (238 * resources.displayMetrics.density).toInt()
        ).apply { bottomMargin = (12 * resources.displayMetrics.density).toInt() })

        val live = TextView(this).apply {
            text = "●  TRANSMISIÓN EN VIVO"
            textSize = 14f
            setTextColor(Color.rgb(255, 104, 143))
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        val subtitle = TextView(this).apply {
            text = "Tu compañía, tu música y tus mejores momentos."
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(224, 234, 247))
            setPadding(0, 12, 0, 10)
        }
        pulse = TextView(this).apply {
            text = "♫   ♪   ♫   ♪   ♫"
            textSize = 36f
            gravity = Gravity.CENTER
            setTextColor(cyan)
            setPadding(0, 16, 0, 10)
        }
        status = TextView(this).apply {
            text = "Preparando la emisora…"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setPadding(0, 0, 0, 18)
        }
        playButton = Button(this).apply {
            text = "ESCUCHAR EN VIVO"
            isEnabled = false
            styleButton(this, pink)
            setOnClickListener { togglePlayback() }
        }
        val whatsapp = Button(this).apply {
            text = "COMPARTIR POR WHATSAPP"
            styleButton(this, green)
            setOnClickListener {
                val shareText = "Escucha SLILMA RADIO en vivo: ${RadioService.RADIO_URL}"
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, shareText)
                    setPackage("com.whatsapp")
                }
                try { startActivity(send) } catch (_: Exception) {
                    startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }, "Compartir SLILMA RADIO"))
                }
            }
        }
        val facebook = Button(this).apply {
            text = "VISÍTANOS EN FACEBOOK"
            styleButton(this, cyan)
            setOnClickListener {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.facebook.com/artesslilma?locale=es_LA")))
            }
        }

        listOf(live, subtitle, pulse, status, playButton, whatsapp, facebook).forEachIndexed { index, view ->
            root.addView(view, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = ((if (index >= 4) 12 else 6) * resources.displayMetrics.density).toInt()
            })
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
