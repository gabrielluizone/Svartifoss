package com.svartifoss.snfell.view.settings

import android.content.Context
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.annotation.Keep
import androidx.appcompat.widget.SwitchCompat
import androidx.appcompat.widget.Toolbar
import androidx.core.view.descendants
import androidx.core.view.doOnLayout
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.button.MaterialButton
import com.google.android.material.checkbox.MaterialCheckBox
import com.google.android.material.chip.Chip
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.radiobutton.MaterialRadioButton
import com.google.android.material.switchmaterial.SwitchMaterial
import com.google.android.material.tabs.TabLayout
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.theme.MaterialComponentsViewInflater
import com.svartifoss.snfell.view.CenteredLabel

/**
 * Apply the phone family after XML text appearances and before measurement. AppCompat gives each
 * window its own inflater. This also covers recycled rows and dialogs without scanning every
 * layout pass, and lets font samples replace the family when the adapter binds them.
 */
@Keep
class PhoneFontInflater : MaterialComponentsViewInflater() {
    private var resolved = false
    private var family: Typeface? = null

    private fun font(context: Context): Typeface? {
        if (!resolved) {
            family = PhoneTypeface.current(context)
            resolved = true
        }
        return family
    }

    private fun <T : TextView> T.styled(): T = apply { PhoneTypeface.applyTo(this, font(context)) }

    override fun createTextView(context: Context, attrs: AttributeSet) =
            super.createTextView(context, attrs).styled()

    override fun createButton(context: Context, attrs: AttributeSet) =
            super.createButton(context, attrs).styled()

    override fun createEditText(context: Context, attrs: AttributeSet) =
            super.createEditText(context, attrs).styled()

    override fun createCheckedTextView(context: Context, attrs: AttributeSet) =
            super.createCheckedTextView(context, attrs).styled()

    override fun createCheckBox(context: Context, attrs: AttributeSet) =
            super.createCheckBox(context, attrs).styled()

    override fun createRadioButton(context: Context, attrs: AttributeSet) =
            super.createRadioButton(context, attrs).styled()

    // Fully qualified XML tags bypass the short-name factories above.
    override fun createView(context: Context, name: String, attrs: AttributeSet): View? {
        if ((name == SwitchMaterial::class.java.name || name == SwitchCompat::class.java.name) &&
                PhoneTheme.isExpressive(context)) {
            return MaterialSwitch(context, attrs).styled()
        }
        val face = font(context) ?: return super.createView(context, name, attrs)
        val view = when (name) {
            CenteredLabel::class.java.name -> CenteredLabel(context, attrs)
            MaterialButton::class.java.name -> MaterialButton(context, attrs)
            MaterialCheckBox::class.java.name -> MaterialCheckBox(context, attrs)
            MaterialRadioButton::class.java.name -> MaterialRadioButton(context, attrs)
            TextInputEditText::class.java.name -> TextInputEditText(context, attrs)
            SwitchMaterial::class.java.name -> SwitchMaterial(context, attrs)
            SwitchCompat::class.java.name -> SwitchCompat(context, attrs)
            Chip::class.java.name -> Chip(context, attrs)
            Toolbar::class.java.name -> Toolbar(context, attrs)
            TabLayout::class.java.name -> TabLayout(context, attrs)
            BottomNavigationView::class.java.name -> BottomNavigationView(context, attrs)
            else -> return super.createView(context, name, attrs)
        }
        when (view) {
            is TextView -> PhoneTypeface.applyTo(view, face)
            // These controls create their labels internally and apply their own text appearances.
            is ViewGroup -> view.doOnLayout {
                view.descendants.filterIsInstance<TextView>().forEach { PhoneTypeface.applyTo(it, face) }
            }
        }
        return view
    }
}
