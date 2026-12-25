package com.svartifoss.snfell.view.settings

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.svartifoss.snfell.view.SystemBars
import com.svartifoss.snfell.R
import com.svartifoss.snfell.view.actionlist.SavedShortcutsFragment

/** Entry point for Android shares and watch queue imports. The library and editor live in Actions. */
class PlaylistShortcutsActivity : AppCompatActivity() {
    private val shortcuts get() = supportFragmentManager.findFragmentById(
            R.id.shortcuts_container) as SavedShortcutsFragment
    private var pendingImport: Intent? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_playlist_shortcuts)
        findViewById<View>(R.id.button_back).setOnClickListener { finish() }
        findViewById<View>(R.id.button_add).setOnClickListener { shortcuts.addShortcut() }
        if (savedInstanceState == null) pendingImport = intent
    }

    override fun onStart() {
        super.onStart()
        SystemBars.runBehind(this, findViewById(R.id.recycler))
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingImport = intent
    }

    override fun onResumeFragments() {
        super.onResumeFragments()
        pendingImport?.let(shortcuts::importShortcut)
        pendingImport = null
    }
}
