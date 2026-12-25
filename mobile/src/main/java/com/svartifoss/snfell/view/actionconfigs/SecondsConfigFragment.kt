package com.svartifoss.snfell.view.actionconfigs

import android.widget.EditText
import android.widget.TextView
import androidx.annotation.StringRes
import com.svartifoss.snfell.R
import com.svartifoss.snfell.actions.PhoneAction

/** How far an action that jumps by seconds goes. */
abstract class SecondsConfigFragment<T : PhoneAction>(@StringRes private val label: Int) :
        ActionConfigFragment<T>(R.layout.fragment_config_seconds) {

    protected abstract var T.seconds: Int

    private val box get() = requireView().findViewById<EditText>(R.id.seconds_box)

    override fun onLoad(action: T) {
        requireView().findViewById<TextView>(R.id.seconds_label).setText(label)
        box.setText(action.seconds.toString())
    }

    override fun save(action: T) {
        secondsFrom(box.text)?.let { action.seconds = it }
    }
}

/** The amount in [typed], or null when the box was left empty or at zero. The action then keeps the
 *  one it had. */
internal fun secondsFrom(typed: CharSequence): Int? =
        typed.toString().trim().toIntOrNull()?.takeIf { it > 0 }
