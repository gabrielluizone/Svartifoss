package com.svartifoss.snfell.view.settings

import androidx.annotation.StringRes
import com.svartifoss.snfell.R

/**
 * What each stored colour-treatment value is called and what it does, for the surfaces that
 * explain a treatment rather than only name it: the picker's rows and the Colors page's card.
 *
 * The names are the `wear_*color_treatment_entries` arrays' own strings - the arrays reference
 * them - so a row and the setting's summary can never call one treatment two things. The values are
 * stored in saved faces, backups and published themes and are never renamed; only these labels
 * moved, which is how "Expressive" became "Album palette" (it is the cover's Palette swatches as
 * found, not Material's Expressive scheme) and "Desaturated" became "Soft album color".
 *
 * "Material You" is deliberately not translated: it is the name of Google's design, used as is in
 * every language, so its string is `translatable="false"`.
 */
internal object ColorTreatmentCatalog {

    /** The value a per-element picker uses for "whatever the watch-wide treatment is". */
    const val FOLLOW = "follow"

    @StringRes
    fun nameFor(value: String): Int? = when (value) {
        FOLLOW -> R.string.wear_color_treatment_name_follow
        "normal" -> R.string.wear_color_treatment_name_normal
        "desaturated" -> R.string.wear_color_treatment_name_desaturated
        "material_you" -> R.string.wear_color_treatment_name_material_you
        "expressive" -> R.string.wear_color_treatment_name_expressive
        "backdrop" -> R.string.wear_color_treatment_name_backdrop
        "highlight" -> R.string.wear_color_treatment_name_highlight
        "vivid" -> R.string.wear_color_treatment_name_vivid
        "true_color" -> R.string.wear_color_treatment_name_true_color
        "subtle" -> R.string.wear_color_treatment_name_subtle
        "complementary" -> R.string.wear_color_treatment_name_complementary
        "triadic" -> R.string.wear_color_treatment_name_triadic
        "analogous" -> R.string.wear_color_treatment_name_analogous
        "monochrome" -> R.string.wear_color_treatment_name_monochrome
        "duotone" -> R.string.wear_color_treatment_name_duotone
        else -> null
    }

    /**
     * The one-line description under a treatment's name, or null for a value that has none:
     * "follow" is described by the treatment it follows (the caller shows that one's name), and
     * the title's "face" option names itself.
     */
    @StringRes
    fun descriptionFor(value: String): Int? = when (value) {
        "normal" -> R.string.wear_color_treatment_description_normal
        "desaturated" -> R.string.wear_color_treatment_description_desaturated
        "material_you" -> R.string.wear_color_treatment_description_material_you
        "expressive" -> R.string.wear_color_treatment_description_expressive
        "backdrop" -> R.string.wear_color_treatment_description_backdrop
        "highlight" -> R.string.wear_color_treatment_description_highlight
        "vivid" -> R.string.wear_color_treatment_description_vivid
        "true_color" -> R.string.wear_color_treatment_description_true_color
        "subtle" -> R.string.wear_color_treatment_description_subtle
        "complementary" -> R.string.wear_color_treatment_description_complementary
        "triadic" -> R.string.wear_color_treatment_description_triadic
        "analogous" -> R.string.wear_color_treatment_description_analogous
        "monochrome" -> R.string.wear_color_treatment_description_monochrome
        "duotone" -> R.string.wear_color_treatment_description_duotone
        else -> null
    }
}
