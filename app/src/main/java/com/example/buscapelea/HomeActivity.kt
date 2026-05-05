package com.example.buscapelea

import com.example.buscapelea.BaseActivity

import android.app.PendingIntent
import android.content.Intent
import android.content.IntentFilter
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.os.Build
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.buscapelea.api.hasUserSession
import com.example.buscapelea.util.NfcUtils
import com.example.buscapelea.viewmodel.TournamentViewModel
import com.google.android.material.bottomnavigation.BottomNavigationView

class HomeActivity : BaseActivity() {

    // Activity-scoped → compartido con TournamentFragment (activityViewModels)
    private val tournamentViewModel: TournamentViewModel by viewModels()

    private lateinit var profileFragment:    ProfileFragment
    private lateinit var tournamentFragment: TournamentFragment
    private lateinit var settingsFragment:   SettingsFragment

    private var currentTabId: Int = R.id.nav_profile

    // NFC
    private var nfcAdapter: NfcAdapter? = null
    private var pendingIntent: PendingIntent? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!hasUserSession()) {
            startActivity(Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
            return
        }

        setContentView(R.layout.activity_home)

        if (savedInstanceState == null) {
            profileFragment    = ProfileFragment()
            tournamentFragment = TournamentFragment()
            settingsFragment   = SettingsFragment()
            supportFragmentManager.beginTransaction()
                .add(R.id.fragmentContainer, profileFragment,    "profile")
                .add(R.id.fragmentContainer, tournamentFragment, "tournament")
                .add(R.id.fragmentContainer, settingsFragment,   "settings")
                .hide(tournamentFragment)
                .hide(settingsFragment)
                .commit()
        } else {
            profileFragment    = supportFragmentManager.findFragmentByTag("profile")    as ProfileFragment
            tournamentFragment = supportFragmentManager.findFragmentByTag("tournament") as TournamentFragment
            settingsFragment   = supportFragmentManager.findFragmentByTag("settings")   as SettingsFragment
        }

        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNav)
        bottomNav.setOnItemSelectedListener { item ->
            currentTabId = item.itemId
            when (item.itemId) {
                R.id.nav_profile    -> showFragment(profileFragment)
                R.id.nav_tournament -> showFragment(tournamentFragment)
                R.id.nav_settings   -> showFragment(settingsFragment)
            }
            true
        }

        setupNfc()
    }

    private fun setupNfc() {
        nfcAdapter = NfcAdapter.getDefaultAdapter(this) ?: return
        val intent = Intent(this, javaClass).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        pendingIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
            PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        else
            PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT)
    }

    override fun onResume() {
        super.onResume()
        nfcAdapter?.enableForegroundDispatch(
            this, pendingIntent,
            arrayOf(IntentFilter(NfcAdapter.ACTION_TAG_DISCOVERED)),
            arrayOf(arrayOf(android.nfc.tech.NfcA::class.java.name))
        )
    }

    override fun onPause() {
        super.onPause()
        nfcAdapter?.disableForegroundDispatch(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action !in listOf(
                NfcAdapter.ACTION_TAG_DISCOVERED,
                NfcAdapter.ACTION_TECH_DISCOVERED,
                NfcAdapter.ACTION_NDEF_DISCOVERED)) return

        val tag: Tag? = intent.getParcelableExtra(NfcAdapter.EXTRA_TAG)
        if (tag != null && currentTabId == R.id.nav_tournament) {
            tournamentViewModel.handleNfcScan(NfcUtils.byteArrayToHexString(tag.id))
        }
    }

    private fun showFragment(target: Fragment) {
        supportFragmentManager.beginTransaction()
            .hide(profileFragment)
            .hide(tournamentFragment)
            .hide(settingsFragment)
            .show(target)
            .commit()
    }
}
