package com.example.buscapelea

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.buscapelea.util.ThemeManager

abstract class BaseActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeManager.applyTheme(this)
        super.onCreate(savedInstanceState)
    }
}
