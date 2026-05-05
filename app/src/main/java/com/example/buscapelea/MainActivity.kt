package com.example.buscapelea

import com.example.buscapelea.BaseActivity

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.app.PendingIntent
import android.content.Intent
import android.content.IntentFilter
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.os.Build
import android.os.Bundle
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.Animation
import android.view.animation.AnimationUtils
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import android.view.View
import android.widget.Button
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.buscapelea.api.ApiClient
import com.example.buscapelea.api.saveUserSession
import com.example.buscapelea.util.NfcUtils
import com.example.buscapelea.viewmodel.LoginUiState
import com.example.buscapelea.viewmodel.MainViewModel
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

class MainActivity : BaseActivity() {

    private val viewModel: MainViewModel by viewModels()

    private var nfcAdapter: NfcAdapter? = null
    private var pendingIntent: PendingIntent? = null
    private var intentFiltersArray: Array<IntentFilter>? = null
    private var techListsArray: Array<Array<String>>? = null
    private var pulseAnimation: Animation? = null

    // UID pendiente de llamar al ViewModel (tras la animación)
    private var pendingNfcUid: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val sharedPref    = getSharedPreferences("loginPrefs", MODE_PRIVATE)
        val rememberLogin = sharedPref.getBoolean("remember_login", false)

        if (rememberLogin) {
            val text = findViewById<View>(R.id.tvLoginMessage)
            text.alpha = 0f
            val savedUid = sharedPref.getString("last_nfc_uid", "") ?: ""
            val pokebutton = findViewById<Button>(R.id.button)
            pokebutton.setOnClickListener {
                if (savedUid.isNotBlank()) startLoginAnimation(savedUid)
                else Toast.makeText(this, "Acerca tu NFC para iniciar sesión", Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<ImageButton>(R.id.btnServerConfig).setOnClickListener { showServerUrlDialog() }

        nfcAdapter = NfcAdapter.getDefaultAdapter(this)
        if (nfcAdapter == null) {
            Toast.makeText(this, "Este dispositivo no tiene NFC", Toast.LENGTH_LONG).show()
            finish(); return
        }
        if (!(nfcAdapter?.isEnabled ?: false))
            Toast.makeText(this, "Activa el NFC para iniciar sesión", Toast.LENGTH_LONG).show()

        val intent = Intent(this, javaClass).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        pendingIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
            PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        else
            PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT)

        intentFiltersArray = arrayOf(IntentFilter(NfcAdapter.ACTION_TAG_DISCOVERED))
        techListsArray     = arrayOf(arrayOf(android.nfc.tech.NfcA::class.java.name))

        observeViewModel()
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    when (state) {
                        is LoginUiState.NavigateToHome -> {
                            try {
                                saveUserSession(state.token, state.playerId, state.nombre)
                                startActivity(Intent(this@MainActivity, HomeActivity::class.java))
                                overridePendingTransition(android.R.anim.fade_in, 0)
                                finish()
                            } catch (e: Exception) {
                                Toast.makeText(this@MainActivity, "Error iniciando sesión: ${e.message}", Toast.LENGTH_LONG).show()
                            }
                        }
                        is LoginUiState.NavigateToSetup -> {
                            saveUserSession(state.token, state.playerId, "")
                            startActivity(
                                Intent(this@MainActivity, SetupActivity::class.java)
                                    .putExtra("playerId", state.playerId)
                            )
                            finish()
                        }
                        is LoginUiState.Error -> {
                            Toast.makeText(this@MainActivity, state.message, Toast.LENGTH_LONG).show()
                            resetPokeballPosition()
                            viewModel.resetState()
                        }
                        else -> {}
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        nfcAdapter?.enableForegroundDispatch(this, pendingIntent, intentFiltersArray, techListsArray)
        val text = findViewById<View>(R.id.tvLoginMessage)
        if (text.alpha > 0f) {
            val outer = findViewById<View>(R.id.centerCircleOuter)
            pulseAnimation = AnimationUtils.loadAnimation(this, R.anim.pulse_scale)
            outer.startAnimation(pulseAnimation)
        }
    }

    override fun onPause() {
        super.onPause()
        nfcAdapter?.disableForegroundDispatch(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action in listOf(
                NfcAdapter.ACTION_TAG_DISCOVERED,
                NfcAdapter.ACTION_TECH_DISCOVERED,
                NfcAdapter.ACTION_NDEF_DISCOVERED)) {
            try {
                val tag: Tag? = intent.getParcelableExtra(NfcAdapter.EXTRA_TAG)
                if (tag != null) resolveNfcTag(tag)
                else Toast.makeText(this, "Tag NFC inválido", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(this, "Error al leer NFC: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun resolveNfcTag(tag: Tag) {
        val idBytes = tag.id
        if (idBytes == null) {
            Toast.makeText(this, "UID del tag inválido", Toast.LENGTH_SHORT).show()
            return
        }
        val uidHex    = try {
            NfcUtils.byteArrayToHexString(idBytes)
        } catch (e: Exception) {
            Toast.makeText(this, "Error procesando UID NFC", Toast.LENGTH_SHORT).show()
            return
        }
        val sharedPref = getSharedPreferences("loginPrefs", MODE_PRIVATE)
        val adminUid  = sharedPref.getString("admin_nfc_uid", "") ?: ""

        when {
            adminUid.isBlank() -> showAdminSetupDialog(uidHex)
            uidHex == adminUid -> navigateToAdmin()
            else -> {
                sharedPref.edit().putString("last_nfc_uid", uidHex).apply()
                try {
                    startLoginAnimation(uidHex)
                } catch (e: Exception) {
                    Toast.makeText(this, "Error iniciando animación: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun showAdminSetupDialog(uidHex: String) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Configuración inicial")
            .setMessage("¿Registrar este tag como administrador?\nUID: $uidHex")
            .setPositiveButton("Registrar") { _, _ ->
                getSharedPreferences("loginPrefs", MODE_PRIVATE)
                    .edit().putString("admin_nfc_uid", uidHex).apply()
                navigateToAdmin()
            }
            .setNegativeButton("Cancelar", null).show()
    }

    private fun navigateToAdmin() {
        startActivity(Intent(this, AdminActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
    }

    private fun startLoginAnimation(nfcUid: String) {
        pendingNfcUid = nfcUid
        findViewById<View>(R.id.centerCircleOuter).clearAnimation()
        pulseAnimation = null

        val topHalf           = findViewById<View?>(R.id.topHalf)
        val middleStripe      = findViewById<View?>(R.id.middleStripe)
        val middleStripeUpper = findViewById<View?>(R.id.middleStripeUpper)
        val bottomHalf        = findViewById<View?>(R.id.bottomHalf)
        val centerOuter       = findViewById<View?>(R.id.centerCircleOuter)
        val centerInner       = findViewById<View?>(R.id.centerCircleInner)
        val text              = findViewById<View?>(R.id.tvLoginMessage)
        val screenHeight      = resources.displayMetrics.heightPixels.toFloat()

        if (topHalf == null || middleStripe == null || middleStripeUpper == null ||
            bottomHalf == null || centerOuter == null || centerInner == null || text == null) {
            Toast.makeText(this, "Interfaz de login incompleta", Toast.LENGTH_LONG).show()
            return
        }

        val animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration      = 800
            interpolator  = AccelerateDecelerateInterpolator()
            addUpdateListener { anim ->
                val p = anim.animatedValue as Float
                topHalf.translationY           = -screenHeight * p
                centerOuter.translationY       = -screenHeight * p
                centerInner.translationY       = -screenHeight * p
                middleStripeUpper.translationY = -screenHeight * p
                middleStripe.translationY      =  screenHeight * p
                bottomHalf.translationY        =  screenHeight * p
                text.alpha = 0f
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    pendingNfcUid?.let { viewModel.loginWithNfc(it) }
                }
            })
        }
        animator.start()
    }

    private fun showServerUrlDialog() {
        val sharedPref = getSharedPreferences("loginPrefs", MODE_PRIVATE)
        val current = sharedPref.getString("api_base_url", ApiClient.DEFAULT_BASE_URL) ?: ApiClient.DEFAULT_BASE_URL
        val edit = EditText(this).apply { setText(current) }
        val container = LinearLayout(this).apply {
            setPadding(48, 16, 48, 0)
            addView(edit)
        }
        MaterialAlertDialogBuilder(this)
            .setTitle("URL del servidor")
            .setMessage("Ejemplo: http://192.168.1.108:8080/")
            .setView(container)
            .setPositiveButton("Guardar") { _, _ ->
                val newUrl = edit.text.toString().trim().let {
                    if (it.endsWith("/")) it else "$it/"
                }
                sharedPref.edit().putString("api_base_url", newUrl).apply()
                ApiClient.reset()
                Toast.makeText(this, "URL → $newUrl", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun resetPokeballPosition() {
        listOf(
            R.id.topHalf, R.id.middleStripe, R.id.middleStripeUpper,
            R.id.bottomHalf, R.id.centerCircleOuter, R.id.centerCircleInner
        ).forEach { id -> findViewById<View>(id).translationY = 0f }
        findViewById<View>(R.id.tvLoginMessage).alpha = 1f
        val outer = findViewById<View>(R.id.centerCircleOuter)
        pulseAnimation = AnimationUtils.loadAnimation(this, R.anim.pulse_scale)
        outer.startAnimation(pulseAnimation)
    }
}
