package com.svartifoss.snfell.view.mainactivity

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.AdaptiveTextContrast
import com.svartifoss.snfell.quickstart.QuickStartActivity
import com.svartifoss.snfell.setup.SetupCheckActivity
import com.svartifoss.snfell.view.RowBlocks
import com.svartifoss.snfell.view.SvtfsAccent

/**
 * One page of the help screen ([HelpActivity]): the phone app or the watch, as [HelpGuide] lists
 * them. Purely informational, so it needs no DI or view model.
 */
class TutorialFragment : Fragment() {

    private val page: HelpPage
        get() = HelpPage.entries.getOrNull(arguments?.getInt(ARG_PAGE) ?: 0) ?: HelpPage.PHONE

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return inflater.inflate(R.layout.fragment_tutorial, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // This is a standalone Activity, outside MainActivity's live accent traversal, so every
        // accent-coloured element here needs its own one-shot resolve - the layout's own
        // @color/svtfs_accent is the static Svartifoss default and would stay sage under any other
        // accent. Resolved once and passed down: resolve() reads SharedPreferences.
        val accent = SvtfsAccent.resolve(requireContext())
        val onAccent = if (AdaptiveTextContrast.prefersDarkText(accent)) Color.BLACK else Color.WHITE

        view.findViewById<TextView>(R.id.tutorial_intro).setText(when (page) {
            HelpPage.PHONE -> R.string.tutorial_phone_intro
            HelpPage.WATCH -> R.string.tutorial_intro
        })
        view.findViewById<TextView>(R.id.tutorial_tip).apply {
            setText(when (page) {
                HelpPage.PHONE -> R.string.tutorial_tip
                HelpPage.WATCH -> R.string.tutorial_watch_tip
            })
            setTextColor(accent)
        }

        view.findViewById<View>(R.id.tutorial_buttons).visibility =
                if (page == HelpPage.PHONE) View.VISIBLE else View.GONE
        if (page == HelpPage.PHONE) {
            view.findViewById<MaterialButton>(R.id.button_quick_start).apply {
                backgroundTintList = ColorStateList.valueOf(accent)
                setTextColor(onAccent)
                setOnClickListener { QuickStartActivity.open(requireContext()) }
            }
            view.findViewById<MaterialButton>(R.id.button_setup_check).apply {
                backgroundTintList = ColorStateList.valueOf(accent)
                setTextColor(onAccent)
                setOnClickListener { startActivity(Intent(requireContext(), SetupCheckActivity::class.java)) }
            }
        }

        val container = view.findViewById<LinearLayout>(R.id.tutorial_sections)
        val inflater = LayoutInflater.from(requireContext())
        HelpGuide.sections(page).forEach { section ->
            val heading = inflater.inflate(R.layout.item_tutorial_section, container, false) as TextView
            heading.setText(section.title)
            container.addView(heading)
            section.cards.forEach { card ->
                val cardView = inflater.inflate(R.layout.item_tutorial_card, container, false)
                bindCard(cardView, card, accent)
                container.addView(cardView)
            }
        }
        RowBlocks.group(container) { it is MaterialCardView }
    }

    private fun bindCard(card: View, content: HelpCard, accent: Int) {
        val iconView = card.findViewById<ImageView>(R.id.tutorial_card_icon)
        iconView.setImageResource(content.icon)
        iconView.imageTintList = ColorStateList.valueOf(accent)
        card.findViewById<TextView>(R.id.tutorial_card_title).setText(content.title)
        card.findViewById<TextView>(R.id.tutorial_card_desc).setText(content.description)
        val path = pathText(content.path)
        card.findViewById<TextView>(R.id.tutorial_card_path).apply {
            text = path
            setTextColor(accent)
            visibility = if (path.isNullOrBlank()) View.GONE else View.VISIBLE
        }
    }

    /** "Controls › Music playing / No playback", with the same separator settings search uses. */
    private fun pathText(path: HelpPath): String? {
        val steps = path.map { names -> names.joinToString(" / ") { getString(it) } }
        if (steps.isEmpty()) return null
        return steps.reduce { place, next -> getString(R.string.settings_search_breadcrumb, place, next) }
    }

    companion object {
        private const val ARG_PAGE = "page"

        fun newInstance(page: HelpPage) = TutorialFragment().apply {
            arguments = bundleOf(ARG_PAGE to page.ordinal)
        }
    }
}
