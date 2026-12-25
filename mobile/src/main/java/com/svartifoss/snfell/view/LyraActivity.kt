package com.svartifoss.snfell.view

import android.content.Context
import androidx.appcompat.app.AppCompatActivity
import com.svartifoss.snfell.view.settings.PhoneTheme

/** A screen of the phone app, in the colours [PhoneTheme] gives it. */
abstract class LyraActivity : AppCompatActivity() {
    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(PhoneTheme.dress(newBase))
}
