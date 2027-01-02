import { readFileSync } from "node:fs";

/**
 * Public theme schema mirrored from FaceScopedPreferences.SCOPED_DEFINITIONS.
 *
 * The publisher cannot execute Android/Kotlin code, so this table deliberately fails closed when
 * the app grows a new appearance preference. Update it in the same change as the Android schema.
 */
export const PROFILE_SCHEMA_VERSION = 1;
export const SUBMISSION_SCHEMA_VERSION = 2;
export const PROFILE_REVISION = 1;
export const MINIMUM_APP_VERSION = "5.0";

/**
 * Every minimum app version a theme already in the catalogue may carry.
 *
 * A theme keeps the version it was published under. One published before a setting existed simply
 * lacks that setting, and every app from its version on fills the gap from the base face's default
 * - so it stays installable where it always was, and rewriting its version to the current one
 * would only hide it from installs that can read it. Newly published themes always carry
 * MINIMUM_APP_VERSION; add the old value here whenever that constant moves, or every theme
 * published before the move fails validation and the whole publishing run stops.
 */
export const PUBLISHED_APP_VERSIONS = Object.freeze([
    "4.0",
    "4.3",
    "4.4.4",
    MINIMUM_APP_VERSION,
    ...Object.keys(valueMinimumAppVersions()).filter((version) => version !== MINIMUM_APP_VERSION),
]);

/**
 * Values a picker gained after MINIMUM_APP_VERSION, by the first app version that can read them.
 *
 * A new *setting* moves MINIMUM_APP_VERSION, because every published profile is materialized with
 * every setting. A new *value* of an existing setting does not: a theme that leaves it unused
 * installs on every app the vocabulary already reached. A theme that uses one does not install on
 * an older app at all - that app's own copy of the constraints refuses the unknown value and the
 * install fails, after the gallery has offered it - so such a theme is published under the version
 * that ships the value (minimumAppVersionForSettings), and the gallery says "requires a newer app"
 * instead. Keyed by version, then by the constraints asset's value-set names.
 */
export const VALUE_MINIMUM_APP_VERSIONS = valueMinimumAppVersions();

function valueMinimumAppVersions() {
    const colourTreatments442 = Object.freeze(["material_you", "vivid", "true_color", "subtle"]);
    const oneToneGlass50 = ["clear_glass_light", "clear_glass_dark", "frosted_glass_light", "frosted_glass_dark"];
    // The panels that come with the new layouts, under the layouts' own keys.
    const layoutQueues50 = Object.freeze(["satellite", "movement", "swell", "cassette", "acoustic", "lunar", "departures", "cutout", "tuner", "countdown", "ticket", "transit", "side_a", "wheel", "stars", "encore", "bento", "eight_bit", "kaleido", "cookie", "geysir", "hourglass", "sonar", "instant", "rose_window", "lava", "neon_sign", "console", "contour", "enso", "herbarium", "saddle", "stack", "zine", "choir", "lumen", "datamosh", "cypher", "eight_oh_eight", "overture", "keys", "hoarfrost", "penzance", "anvil", "porteira", "paredao", "calcadao", "laser", "photocard", "lamplight"]);
    const standalonePanels50 = Object.freeze(["neon_tube", "brushed", "jelly", "blueprint", "stitched", "pager"]);
    const layoutPanels50 = Object.freeze(["basalt", "satellite", "movement", "swell", "cassette", "acoustic", "lunar", "departures", "cutout", "tuner", "countdown", "ticket", "transit", "side_a", "wheel", "stars", "encore", "bento", "eight_bit", "kaleido", "cookie", "geysir", "hourglass", "sonar", "instant", "rose_window", "lava", "neon_sign", "console", "contour", "enso", "herbarium", "saddle", "stack", "zine", "choir", "lumen", "datamosh", "cypher", "eight_oh_eight", "overture", "keys", "hoarfrost", "penzance", "anvil", "porteira", "paredao", "calcadao", "laser", "photocard", "lamplight"]);
    return Object.freeze({
        "4.4.2": Object.freeze({
            colorTreatment: colourTreatments442,
            componentColorTreatment: colourTreatments442,
            titleColorMode: colourTreatments442,
        }),
        "5.0": Object.freeze({
            colorTreatment: Object.freeze(["backdrop", "highlight"]),
            componentColorTreatment: Object.freeze(["backdrop", "highlight"]),
            titleColorMode: Object.freeze(["backdrop", "highlight"]),
            albumArtFilter: Object.freeze(["pixel", "noir", "selenium", "instant", "slide_film", "retro_color", "cocoa", "toy_camera", "negative", "peach", "mint", "glacier", "neon", "autumn", "blossom", "lagoon", "desert", "emerald", "ruby", "gilded", "amber", "terminal", "haze", "midnight", "velvet", "hue_swap", "chrome", "indigo", "pop_duotone"]),
            coverShape: Object.freeze(["cookie", "moon", "soft", "rounder", "cushion", "leaf_mirrored", "drop_top_right", "drop_bottom_right", "drop_bottom_left", "bullet", "bullet_right", "tab", "banner", "pebble_mirrored"]),
            queueCoverShape: Object.freeze(["cookie", "moon", "soft", "rounder", "cushion", "leaf_mirrored", "drop_top_right", "drop_bottom_right", "drop_bottom_left", "bullet", "bullet_right", "tab", "banner", "pebble_mirrored"]),
            // A key named twice in this object keeps only the second value, so the looks that
            // belong to no layout are listed with the layouts' own.
            volumeStyle: Object.freeze([...layoutPanels50, ...standalonePanels50]),
            quickPanelStyle: Object.freeze([...layoutPanels50, ...standalonePanels50]),
            upNextPillStyle: Object.freeze([...layoutPanels50, ...standalonePanels50]),
            seekStyle: Object.freeze([...layoutPanels50, ...standalonePanels50]),
            // The queue of Basalt is an older style, so it asks for nothing new.
            overlayStyle: Object.freeze([...layoutQueues50, ...standalonePanels50]),
            seekLayout: Object.freeze(["edge_wave", "acoustic_rosette", "ticket_barcode"]),
            transportStyle: Object.freeze(["dark_sides", "dark_center", "two_colors", "full_color", "white",
                "translucent", "icons_only", "clear_glass", "frosted_glass", ...oneToneGlass50,
                "glass_pill_light", "glass_pill_dark"]),
            buttonBackground: Object.freeze(oneToneGlass50),
            // The always-on screen of any layout, which every one of the panels above is named after.
            aodStyle: Object.freeze(["metadata", ...layoutPanels50]),
            colorModifier: Object.freeze(["muted", "deep", "bright", "neon", "greyscale", "earthy", "icy", "sunset", "golden", "rosy", "violet", "verdant", "oceanic"]),
            elementColorModifier: Object.freeze(["muted", "deep", "bright", "neon", "greyscale", "earthy", "icy", "sunset", "golden", "rosy", "violet", "verdant", "oceanic"]),
            textShadowStyle: Object.freeze(["deep", "halo", "neon", "crisp", "drift", "mist", "stamp"]),
            textShadowColorMode: Object.freeze(["grey", "album_light", "album_dark"]),
            textOutlineStyle: Object.freeze(["fine", "heavy", "poster"]),
            textBackdropStyle: Object.freeze(["veil", "medium", "dense"]),
            textCase: Object.freeze(["sentence", "alternating", "inverted"]),
            playerShadingStyle: Object.freeze(["top_left_corner", "top_right_corner", "bottom_left_corner", "soft_vignette", "deep_floor", "low_horizon", "letterbox", "pillarbox", "top_spotlight", "bottom_spotlight", "diagonal_band", "ring", "light_filter", "heavy_filter"]),
            backgroundLayerShade: Object.freeze(["top_left_corner", "top_right_corner", "bottom_left_corner", "soft_vignette", "deep_floor", "low_horizon", "letterbox", "pillarbox", "top_spotlight", "bottom_spotlight", "diagonal_band", "ring", "light_filter", "heavy_filter"]),
            accentFloor: Object.freeze(["hint", "gentle", "rich", "blaze", "horizon", "tide", "ember"]),
            backgroundLayerFloor: Object.freeze(["hint", "gentle", "rich", "blaze", "horizon", "tide", "ember"]),
            buttonShape: Object.freeze(["cushion", "pebble_reverse", "bullet", "bullet_right", "tab", "banner", "teardrop", "mixed_shapes", "cookie", "clover", "tilted_pill"]),
            buttonCurve: Object.freeze(["arc_low", "arc_high", "curved_subtle", "curved_strong"]),
            queueRowShape: Object.freeze(["subtle", "leaf_mirrored", "bullet", "bullet_right", "tab", "banner"]),
            titleTextMode: Object.freeze(["wrap4"]),
            clockColorMode: Object.freeze(["black", "grey", "warm_white", "cool_white", "gold", "amber", "rose", "mint", "sky", "lavender"]),
            aodColorMode: Object.freeze(["grey", "warm_white", "cool_white", "gold", "amber", "rose", "mint", "sky", "lavender"]),
            albumAccentSource: Object.freeze(["dominant", "colorful"]),
            listRowSize: Object.freeze(["snug", "roomy"]),
            font: Object.freeze(["doto", "pixelify_sans", "chakra_petch", "tektur", "michroma", "audiowide", "share_tech_mono", "vt323", "major_mono_display", "bungee", "monoton", "jetbrains_mono", "martian_mono", "dm_mono", "geist_mono", "azeret_mono", "geist", "onest", "hanken_grotesk", "schibsted_grotesk", "albert_sans", "archivo", "epilogue", "nunito_sans", "comfortaa", "fredoka", "big_shoulders", "antonio", "fjalla_one", "eb_garamond", "newsreader", "young_serif", "instrument_serif", "bodoni_moda", "cinzel", "literata", "gloock", "pacifico", "great_vibes", "shadows_into_light"]),
            fontWithFollow: Object.freeze(["doto", "pixelify_sans", "chakra_petch", "tektur", "michroma", "audiowide", "share_tech_mono", "vt323", "major_mono_display", "bungee", "monoton", "jetbrains_mono", "martian_mono", "dm_mono", "geist_mono", "azeret_mono", "geist", "onest", "hanken_grotesk", "schibsted_grotesk", "albert_sans", "archivo", "epilogue", "nunito_sans", "comfortaa", "fredoka", "big_shoulders", "antonio", "fjalla_one", "eb_garamond", "newsreader", "young_serif", "instrument_serif", "bodoni_moda", "cinzel", "literata", "gloock", "pacifico", "great_vibes", "shadows_into_light"]),
            overlayBackdrop: Object.freeze(["halftone", "pinstripe", "honeycomb", "checker", "equalizer", "sunburst", "grooves", "bricks", "stained_glass", "ripples", "sand", "wax", "leather", "concrete", "pavement", "led_wall", "speaker_cloth", "pipes"]),
            surfaceOverlayBackdrop: Object.freeze(["halftone", "pinstripe", "honeycomb", "checker", "equalizer", "sunburst", "grooves", "bricks", "stained_glass", "ripples", "sand", "wax", "leather", "concrete", "pavement", "led_wall", "speaker_cloth", "pipes"]),
        }),
    });
}

/** Dotted numeric app versions compared part by part ("4.4.2" > "4.4" > "4.3"). */
export function compareAppVersions(a, b) {
    const left = String(a).split(".").map((part) => Number.parseInt(part, 10) || 0);
    const right = String(b).split(".").map((part) => Number.parseInt(part, 10) || 0);
    for (let index = 0; index < Math.max(left.length, right.length); index += 1) {
        const difference = (left[index] ?? 0) - (right[index] ?? 0);
        if (difference !== 0) return Math.sign(difference);
    }
    return 0;
}

/**
 * The newest app version that introduced a value [settings] uses, or null when it uses none of
 * the values listed in VALUE_MINIMUM_APP_VERSIONS.
 */
export function appVersionRequiredByValues(settings) {
    let version = null;
    if (typeof settings !== "object" || settings === null) return version;
    for (const [key, setting] of Object.entries(settings)) {
        const valueSet = COMMUNITY_THEME_CONSTRAINTS.settings[key]?.valueSet;
        if (typeof valueSet !== "string") continue;
        const value = setting?.value;
        for (const [candidate, sets] of Object.entries(VALUE_MINIMUM_APP_VERSIONS)) {
            if ((sets[valueSet] ?? []).includes(value) &&
                    (version === null || compareAppVersions(candidate, version) > 0)) {
                version = candidate;
            }
        }
    }
    return version;
}

/**
 * The least app version that can install a newly published profile holding [settings]:
 * MINIMUM_APP_VERSION, or the version that introduced a value it uses if that is newer.
 */
export function minimumAppVersionForSettings(settings) {
    const required = appVersionRequiredByValues(settings);
    return required !== null && compareAppVersions(required, MINIMUM_APP_VERSION) > 0
        ? required
        : MINIMUM_APP_VERSION;
}

export const MAX_PUBLIC_TEXT_LENGTH = 48;
export const MAX_SETTING_TEXT_LENGTH = 128;
export const MAX_PROFILE_JSON_BYTES = 24 * 1024;

/**
 * These are ThemeAppearance.ALLOWED_BASE_FACES minus ArchivedFaces.COMMUNITY_GALLERY_EXCLUDED.
 *
 * Most archived faces (see ArchivedFaces.KEYS) may still be submitted and installed like any
 * current one - archival only ever hides a face from the on-device pickers. "depth" is the one
 * exception: its own rendering is known to be problematic, so it is left out here on top of being
 * archived.
 */
export const ALLOWED_BASE_FACES = Object.freeze([
    "classic",
    "expressive",
    "vinyl",
    "poster",
    "studio",
    "halo",
    "aurora",
    "eclipse",
    "spectrum",
    "material",
    "immersive",
    "carousel",
    "chat",
    "split",
    "note",
    "verse",
    "metadata",
    "artist",
    "ribbon",
    "frame",
    "matejdro",
    "now_playing",
    "kitkat",
]);

const STRING_SETTINGS = [
    "album_art_filter",
    "album_art_style",
    "screen_buttons_bg_style",
    "wear_skip_icon",
    "screen_buttons_curve_style",
    "screen_buttons_shape",
    "wear_accent_floor",
    "wear_accent_floor_color_mode",
    "wear_accent_floor_custom_color",
    "wear_album_accent_source",
    "wear_aod_art_treatment",
    "wear_aod_color_mode",
    "wear_aod_custom_color",
    "wear_aod_style",
    "wear_artist_color_mode",
    "wear_artist_color_modifier",
    "wear_artist_custom_color",
    "wear_artist_font",
    "wear_artist_text_case",
    "wear_background_layers",
    "wear_carousel_card_shape",
    "wear_chat_cover_shape",
    "wear_clock_color_mode",
    "wear_clock_color_modifier",
    "wear_clock_custom_color",
    "wear_clock_font",
    "wear_color_modifier",
    "wear_color_treatment",
    "wear_expressive_seek_mode",
    "wear_font",
    "wear_gestures_mode",
    "wear_list_row_size",
    "wear_lyrics_backdrop_style",
    "wear_lyrics_font",
    "wear_lyrics_color_mode",
    "wear_lyrics_custom_color",
    "wear_metadata_cover_shape",
    "wear_mini_buttons_mode",
    "wear_normal_color",
    "wear_note_cover_shape",
    "wear_overlay_backdrop_style",
    "wear_player_shading_intensity",
    "wear_player_shading_style",
    "wear_progress_backdrop_style",
    "wear_progress_color_mode",
    "wear_progress_custom_color",
    "wear_progress_layout",
    "wear_progress_style",
    "wear_queue_backdrop_style",
    "wear_queue_color_mode",
    "wear_queue_cover_shape",
    "wear_queue_custom_color",
    "wear_queue_row_shape",
    "wear_queue_style",
    "wear_quick_panel_backdrop_style",
    "wear_quick_panel_color_mode",
    "wear_quick_panel_custom_color",
    "wear_quick_panel_layout",
    "wear_quick_panel_style",
    "wear_screen_theme",
    "wear_artist_text_bg_color_mode",
    "wear_artist_text_bg_custom_color",
    "wear_artist_text_bg_style",
    "wear_artist_outline_color_mode",
    "wear_artist_outline_custom_color",
    "wear_artist_outline_style",
    "wear_artist_shadow_color_mode",
    "wear_artist_shadow_custom_color",
    "wear_artist_shadow_style",
    "wear_seek_layout",
    "wear_seek_marker",
    "wear_play_icon",
    "wear_transport_style",
    "wear_pause_icon",
    "wear_seek_style",
    "wear_shading_color_mode",
    "wear_shading_custom_color",
    "wear_countdown_title_position",
    "wear_cover_shape",
    "wear_countdown_artist_position",
    "wear_split_panel",
    "wear_album_art_source",
    "wear_artist_text_mode",
    "wear_text_block_align",
    "wear_text_block_position",
    "wear_title_color_mode",
    "wear_title_color_modifier",
    "wear_title_custom_color",
    "wear_title_text_bg_color_mode",
    "wear_title_text_bg_custom_color",
    "wear_title_text_bg_style",
    "wear_title_outline_color_mode",
    "wear_title_outline_custom_color",
    "wear_title_outline_style",
    "wear_title_shadow_color_mode",
    "wear_title_shadow_custom_color",
    "wear_title_shadow_style",
    "wear_title_font",
    "wear_title_text_case",
    "wear_title_text_mode",
    "wear_track_time_font",
    "wear_track_time_mode",
    "wear_up_next_pill_style",
    "wear_volume_backdrop_style",
    "wear_volume_color_mode",
    "wear_volume_custom_color",
    "wear_volume_layout",
    "wear_volume_style",
];

const BOOLEAN_SETTINGS = [
    "always_show_time",
    "dim_album_art",
    "wear_album_art_fade",
    "wear_aod_show_art",
    "wear_aod_show_battery",
    "wear_aod_show_clock",
    "wear_aod_show_date",
    "wear_aod_show_mini_buttons",
    "wear_aod_show_pills",
    "wear_aod_show_progress",
    "wear_aod_show_track_info",
    "wear_aod_show_transport",
    "wear_artist_adaptive_contrast",
    "wear_artist_desaturated",
    "wear_artist_font_italic",
    "wear_chat_show_cover",
    "wear_classic_icons_visible",
    "wear_clock_adaptive_contrast",
    "wear_clock_font_italic",
    "wear_dynamic_accent",
    "wear_edge_progress_visible",
    "wear_edge_seek_enabled",
    "wear_font_all_screens",
    "wear_internal_progress_visible",
    "wear_keep_screen_on",
    "wear_metadata_show_core",
    "wear_metadata_show_cover",
    "wear_metadata_show_credits",
    "wear_metadata_show_identifiers",
    "wear_metadata_show_playback",
    "wear_metadata_show_release",
    "wear_metadata_show_technical",
    "wear_normal_color_multi",
    "wear_note_show_cover",
    "wear_title_centered",
    "wear_progress_desaturated",
    "wear_progress_gradient",
    "wear_quadrant_tap_flash",
    "wear_quick_panel_shortcut_cover",
    "wear_show_source_icon",
    "wear_show_track_artist",
    "wear_countdown_drain",
    "wear_acoustic_strings",
    "wear_scene_ground",
    "wear_scene_details",
    "wear_show_track_title",
    "wear_show_up_next_pill",
    "wear_title_adaptive_contrast",
    "wear_title_font_italic",
    "wear_track_time_font_italic",
];

const INT_SETTINGS = [
    "wear_center_touch_size",
    "album_art_blur_radius",
    "album_art_dim_strength",
    "ambient_album_art_opacity",
    "overlay_blur_radius",
    "screen_buttons_bottom_offset",
    "screen_buttons_opacity",
    "wear_aod_intensity",
    "wear_artist_font_opacity",
    "wear_artist_font_scale",
    "wear_artist_font_tracking",
    "wear_artist_font_weight",
    "wear_artist_font_flex_grade",
    "wear_artist_font_flex_optical_size",
    "wear_artist_font_flex_roundness",
    "wear_artist_font_flex_width",
    "wear_artist_shadow_strength",
    "wear_artist_text_bg_opacity",
    "wear_clock_font_scale",
    "wear_clock_font_tracking",
    "wear_clock_font_weight",
    "wear_clock_font_flex_grade",
    "wear_clock_font_flex_optical_size",
    "wear_clock_font_flex_roundness",
    "wear_clock_font_flex_width",
    "wear_clock_opacity",
    "wear_color_hue_shift",
    "wear_font_flex_grade",
    "wear_font_flex_optical_size",
    "wear_font_flex_roundness",
    "wear_font_flex_width",
    "wear_lyrics_font_flex_grade",
    "wear_lyrics_font_flex_optical_size",
    "wear_lyrics_font_flex_roundness",
    "wear_lyrics_font_flex_width",
    "wear_source_icon_opacity",
    "wear_source_icon_scale",
    "wear_title_font_opacity",
    "wear_title_font_scale",
    "wear_title_font_tracking",
    "wear_title_font_weight",
    "wear_title_font_flex_grade",
    "wear_title_font_flex_optical_size",
    "wear_title_font_flex_roundness",
    "wear_title_font_flex_width",
    "wear_title_shadow_strength",
    "wear_title_text_bg_opacity",
    "wear_track_time_font_opacity",
    "wear_track_time_font_scale",
    "wear_track_time_font_tracking",
    "wear_track_time_font_weight",
    "wear_track_time_font_flex_grade",
    "wear_track_time_font_flex_optical_size",
    "wear_track_time_font_flex_roundness",
    "wear_track_time_font_flex_width",
];

export const SETTING_TYPES = Object.freeze(Object.fromEntries([
    ...STRING_SETTINGS.map((key) => [key, "string"]),
    ...BOOLEAN_SETTINGS.map((key) => [key, "boolean"]),
    ...INT_SETTINGS.map((key) => [key, "int"]),
]));

/** Sorted once so both JSON output and canonical digests are independent of input map order. */
export const SETTING_KEYS = Object.freeze(Object.keys(SETTING_TYPES).sort());

// Queued profiles must match a complete released vocabulary before defaults are added.
const KEYS_444 = SETTING_KEYS.filter((key) =>
    !["wear_countdown_drain", "wear_acoustic_strings",
        "wear_countdown_title_position", "wear_countdown_artist_position",
        "wear_cover_shape", "wear_scene_ground", "wear_scene_details",
        "wear_aod_show_mini_buttons", "wear_aod_show_date", "wear_aod_show_battery"].includes(key));

export function has444Settings(face, sortedKeys) {
    return ALLOWED_BASE_FACES.includes(face) &&
        sortedKeys.length === 203 && KEYS_444.length === 203 &&
        sortedKeys.every((key, index) => key === KEYS_444[index]);
}

const KEYS_443 = KEYS_444.filter((key) =>
    !["wear_center_touch_size", "wear_transport_style", "wear_skip_icon"].includes(key));

export function has443Settings(face, sortedKeys) {
    return face !== "now_playing" && face !== "kitkat" && ALLOWED_BASE_FACES.includes(face) &&
        sortedKeys.length === 200 && KEYS_443.length === 200 &&
        sortedKeys.every((key, index) => key === KEYS_443[index]);
}

const CONSTRAINTS_URL = new URL(
    "../../common/src/main/assets/community-theme-constraints.json",
    import.meta.url,
);
const HEX_RGB_OR_EMPTY_PATTERN = "^$|^#[0-9A-F]{6}$";
const HEX_RGB_OR_EMPTY = /^(?:|#[0-9A-F]{6})$/;
const HEX_RGB = /^#[0-9A-F]{6}$/;
const LAYER_RULE_NAME = "background-layer-stack-v1";

function isPlainRecord(value) {
    return typeof value === "object" && value !== null &&
        !Array.isArray(value) && Object.getPrototypeOf(value) === Object.prototype;
}

function constraintError(message) {
    throw new Error(`Invalid community-theme constraints asset: ${message}`);
}

function assertExactConstraintKeys(record, expected, context) {
    const actual = Object.keys(record).sort();
    const wanted = [...expected].sort();
    if (actual.length !== wanted.length || actual.some((key, index) => key !== wanted[index])) {
        constraintError(`${context} has unexpected fields`);
    }
}

function normalizeValueSet(value, context) {
    if (!Array.isArray(value) || value.length === 0 ||
            value.some((item) => typeof item !== "string" || item.length === 0 ||
                    item.length > MAX_SETTING_TEXT_LENGTH) ||
            new Set(value).size !== value.length) {
        constraintError(`${context} must be a nonempty, unique string array`);
    }
    return Object.freeze([...value]);
}

function normalizeFaceSet(value, context, { allowEmpty = false } = {}) {
    if (!Array.isArray(value) || (!allowEmpty && value.length === 0) ||
            value.some((face) => typeof face !== "string" || !ALLOWED_BASE_FACES.includes(face)) ||
            new Set(value).size !== value.length) {
        constraintError(`${context} must be a unique allowed-base-face array`);
    }
    return Object.freeze([...value]);
}

function constraintPrimitiveMatches(definition, value, valueSets, layerRules = {}) {
    switch (definition.type) {
        case "boolean":
            return typeof value === "boolean";
        case "int":
            return Number.isSafeInteger(value) && value >= definition.min && value <= definition.max;
        case "string":
            if (typeof value !== "string") return false;
            if (definition.valueSet !== undefined) return valueSets[definition.valueSet].includes(value);
            if (definition.layerRule !== undefined) {
                return layerStackMatches(layerRules[definition.layerRule], value);
            }
            return definition.colorRule === "empty-or-uppercase-hex-rgb" && HEX_RGB_OR_EMPTY.test(value);
        default:
            return false;
    }
}

/**
 * Mirror of BackgroundLayerStack's grammar, kept byte-for-byte compatible with the Kotlin parser.
 *
 * A drift here does not error - it silently makes the publisher accept a stack the phone refuses,
 * or refuse one it built, so this reads the shape out of the shared contract rather than hard-coding
 * the vocabulary a second time.
 */
function layerStackMatches(rule, value) {
    if (rule === undefined) return false;
    // Empty is the shipped default: nobody has composed a stack and the legacy settings in this
    // same profile are what the recipient renders.
    if (value === "") return true;
    if (value.length > rule.maxLength) return false;
    const parts = value.split("|");
    if (parts[0] !== rule.version || parts.length - 1 > rule.maxLayers) return false;
    return parts.slice(1).every((encoded) => {
        const fields = encoded.split(".");
        if (fields.length < 2 || fields.length > 5) return false;
        const styles = rule.kinds[fields[0]];
        if (styles === undefined || !styles.includes(fields[1])) return false;

        if (fields.length >= 3) {
            const opacity = fields[2];
            if (!/^[0-9]+$/.test(opacity)) return false;
            const parsed = Number(opacity);
            // Compared back against its own decimal so "060" cannot become a second spelling of
            // one composition - the settings digest is taken over this exact string.
            if (String(parsed) !== opacity ||
                    parsed < rule.minOpacity || parsed > rule.maxOpacity) {
                return false;
            }
        }

        const color = fields.length >= 4 ? fields[3] : undefined;
        if (color !== undefined && !rule.colors.includes(color)) return false;
        const custom = fields.length >= 5 ? fields[4] : undefined;
        return color === "custom" ? custom !== undefined && HEX_RGB.test(custom) : custom === undefined;
    });
}

/**
 * Loads the one data-only contract shared with Android public-profile parsing. This deliberately
 * validates its own shape at startup: an app setting added without a semantic constraint makes the
 * trusted publisher fail instead of accidentally treating arbitrary values as meaningful changes.
 */
function loadConstraintContract() {
    let raw;
    try {
        raw = JSON.parse(readFileSync(CONSTRAINTS_URL, "utf8"));
    } catch (error) {
        constraintError(`cannot be loaded (${error instanceof Error ? error.message : "unknown error"})`);
    }
    if (!isPlainRecord(raw)) constraintError("root must be an object");
    assertExactConstraintKeys(
        raw,
        [
            "schemaVersion",
            "colorRules",
            "layerRules",
            "valueSets",
            "originalityApplicableFaces",
            "originalityRequires",
            "legacyReadOnlyValues",
            "settings",
        ],
        "root",
    );
    if (raw.schemaVersion !== 2) constraintError("has an unsupported schemaVersion");
    if (!isPlainRecord(raw.layerRules)) constraintError("layerRules must be an object");
    if (!isPlainRecord(raw.valueSets) || !isPlainRecord(raw.colorRules) ||
            !isPlainRecord(raw.originalityApplicableFaces) ||
            !isPlainRecord(raw.originalityRequires) ||
            !isPlainRecord(raw.legacyReadOnlyValues) || !isPlainRecord(raw.settings)) {
        constraintError("constraint sections must be objects");
    }

    const colorRules = {};
    for (const [name, rule] of Object.entries(raw.colorRules)) {
        if (!isPlainRecord(rule)) constraintError(`color rule ${name} must be an object`);
        assertExactConstraintKeys(rule, ["pattern"], `color rule ${name}`);
        if (name !== "empty-or-uppercase-hex-rgb" || rule.pattern !== HEX_RGB_OR_EMPTY_PATTERN) {
            constraintError(`color rule ${name} is unsupported`);
        }
        colorRules[name] = Object.freeze({ pattern: rule.pattern });
    }

    const valueSets = {};
    for (const [name, values] of Object.entries(raw.valueSets)) {
        if (!/^[a-z][A-Za-z0-9]*$/.test(name)) constraintError(`invalid value-set name ${name}`);
        valueSets[name] = normalizeValueSet(values, `value set ${name}`);
    }

    // The ordered background stack: a *sequence* of enumerated values rather than one of them, so
    // the contract states its whole grammar and this pins it to the single shape implemented here.
    // Same posture as the colour rule above - widening a public input boundary is a decision.
    const layerRules = {};
    for (const [name, rule] of Object.entries(raw.layerRules)) {
        if (name !== LAYER_RULE_NAME) constraintError(`layer rule ${name} is unsupported`);
        if (!isPlainRecord(rule)) constraintError(`layer rule ${name} must be an object`);
        assertExactConstraintKeys(
            rule,
            ["version", "maxLayers", "maxLength", "opacity", "colors", "kinds"],
            `layer rule ${name}`,
        );
        if (typeof rule.version !== "string" || rule.version.length === 0) {
            constraintError(`layer rule ${name} needs a version marker`);
        }
        if (!Number.isSafeInteger(rule.maxLayers) || rule.maxLayers < 1 || rule.maxLayers > 32 ||
                !Number.isSafeInteger(rule.maxLength) || rule.maxLength < 1 || rule.maxLength > 1024) {
            constraintError(`layer rule ${name} has invalid bounds`);
        }
        if (!isPlainRecord(rule.opacity)) constraintError(`layer rule ${name} needs an opacity range`);
        assertExactConstraintKeys(rule.opacity, ["min", "max"], `layer rule ${name} opacity`);
        if (!Number.isSafeInteger(rule.opacity.min) || !Number.isSafeInteger(rule.opacity.max) ||
                rule.opacity.min > rule.opacity.max) {
            constraintError(`layer rule ${name} has an invalid opacity range`);
        }
        const colors = normalizeValueSet(rule.colors, `layer rule ${name} colors`);
        if (!isPlainRecord(rule.kinds) || Object.keys(rule.kinds).length === 0) {
            constraintError(`layer rule ${name} needs at least one kind`);
        }
        const kinds = {};
        for (const [token, setName] of Object.entries(rule.kinds)) {
            // One character, so a kind can never be mistaken for part of a style name.
            if (token.length !== 1) constraintError(`layer rule ${name} kind ${token} must be one character`);
            if (typeof setName !== "string" || valueSets[setName] === undefined) {
                constraintError(`layer rule ${name} kind ${token} references an unknown value set`);
            }
            kinds[token] = valueSets[setName];
        }
        layerRules[name] = Object.freeze({
            version: rule.version,
            maxLayers: rule.maxLayers,
            maxLength: rule.maxLength,
            minOpacity: rule.opacity.min,
            maxOpacity: rule.opacity.max,
            colors,
            kinds: Object.freeze(kinds),
        });
    }

    const actualSettingKeys = Object.keys(raw.settings).sort();
    if (actualSettingKeys.length !== SETTING_KEYS.length ||
            actualSettingKeys.some((key, index) => key !== SETTING_KEYS[index])) {
        constraintError("settings must cover the exact exported setting key set");
    }

    const settings = {};
    for (const key of SETTING_KEYS) {
        const definition = raw.settings[key];
        if (!isPlainRecord(definition) || definition.type !== SETTING_TYPES[key]) {
            constraintError(`setting ${key} has the wrong type or shape`);
        }
        switch (definition.type) {
            case "boolean":
                assertExactConstraintKeys(definition, ["type"], `setting ${key}`);
                settings[key] = Object.freeze({ type: "boolean" });
                break;
            case "int":
                assertExactConstraintKeys(definition, ["type", "min", "max"], `setting ${key}`);
                if (!Number.isSafeInteger(definition.min) || !Number.isSafeInteger(definition.max) ||
                        definition.min > definition.max) {
                    constraintError(`setting ${key} has invalid integer bounds`);
                }
                settings[key] = Object.freeze({
                    type: "int",
                    min: definition.min,
                    max: definition.max,
                });
                break;
            case "string":
                if (typeof definition.valueSet === "string") {
                    assertExactConstraintKeys(definition, ["type", "valueSet"], `setting ${key}`);
                    const values = valueSets[definition.valueSet];
                    if (values === undefined) constraintError(`setting ${key} references an unknown value set`);
                    settings[key] = Object.freeze({
                        type: "string",
                        valueSet: definition.valueSet,
                    });
                } else if (typeof definition.colorRule === "string") {
                    assertExactConstraintKeys(definition, ["type", "colorRule"], `setting ${key}`);
                    if (colorRules[definition.colorRule] === undefined) {
                        constraintError(`setting ${key} references an unknown color rule`);
                    }
                    settings[key] = Object.freeze({
                        type: "string",
                        colorRule: definition.colorRule,
                    });
                } else if (typeof definition.layerRule === "string") {
                    assertExactConstraintKeys(definition, ["type", "layerRule"], `setting ${key}`);
                    if (layerRules[definition.layerRule] === undefined) {
                        constraintError(`setting ${key} references an unknown layer rule`);
                    }
                    settings[key] = Object.freeze({
                        type: "string",
                        layerRule: definition.layerRule,
                    });
                } else {
                    constraintError(`setting ${key} needs a valueSet, colorRule or layerRule`);
                }
                break;
            default:
                constraintError(`setting ${key} has an unsupported type`);
        }
    }

    assertExactConstraintKeys(
        raw.originalityApplicableFaces,
        ["default", "overrides"],
        "originalityApplicableFaces",
    );
    if (!isPlainRecord(raw.originalityApplicableFaces.overrides)) {
        constraintError("originalityApplicableFaces.overrides must be an object");
    }
    const originalityApplicableFaces = {
        default: normalizeFaceSet(
            raw.originalityApplicableFaces.default,
            "originalityApplicableFaces.default",
        ),
        overrides: {},
    };
    for (const [key, faces] of Object.entries(raw.originalityApplicableFaces.overrides)) {
        if (settings[key] === undefined) constraintError(`originality applicability references unknown ${key}`);
        originalityApplicableFaces.overrides[key] = normalizeFaceSet(
            faces,
            `originality applicability for ${key}`,
            { allowEmpty: true },
        );
    }

    const originalityRequires = {};
    for (const [key, rawConditions] of Object.entries(raw.originalityRequires)) {
        if (settings[key] === undefined || !Array.isArray(rawConditions) || rawConditions.length === 0) {
            constraintError(`originality requirements for ${key} must be a nonempty array`);
        }
        const conditions = rawConditions.map((condition, index) => {
            if (!isPlainRecord(condition)) constraintError(`originality condition ${key}[${index}] must be an object`);
            assertExactConstraintKeys(condition, ["setting", "equalsAny"], `originality condition ${key}[${index}]`);
            if (typeof condition.setting !== "string" || settings[condition.setting] === undefined) {
                constraintError(`originality condition ${key}[${index}] references an unknown setting`);
            }
            const candidates = condition.equalsAny;
            if (!Array.isArray(candidates) || candidates.length === 0 ||
                    candidates.some((value) => !constraintPrimitiveMatches(
                        settings[condition.setting], value, valueSets, layerRules,
                    )) ||
                    new Set(candidates.map((value) => JSON.stringify(value))).size !== candidates.length) {
                constraintError(`originality condition ${key}[${index}] has invalid equalsAny values`);
            }
            return Object.freeze({ setting: condition.setting, equalsAny: Object.freeze([...candidates]) });
        });
        originalityRequires[key] = Object.freeze(conditions);
    }

    const legacyReadOnlyValues = {};
    for (const [key, values] of Object.entries(raw.legacyReadOnlyValues)) {
        const definition = settings[key];
        if (definition === undefined || definition.type !== "string" || definition.valueSet === undefined) {
            constraintError(`legacy values for ${key} do not target an enum setting`);
        }
        const normalized = normalizeValueSet(values, `legacy values for ${key}`);
        const canonical = valueSets[definition.valueSet];
        if (normalized.some((value) => canonical.includes(value))) {
            constraintError(`legacy values for ${key} overlap the canonical vocabulary`);
        }
        legacyReadOnlyValues[key] = normalized;
    }

    return Object.freeze({
        schemaVersion: 2,
        colorRules: Object.freeze(colorRules),
        layerRules: Object.freeze(layerRules),
        valueSets: Object.freeze(valueSets),
        originalityApplicableFaces: Object.freeze({
            default: originalityApplicableFaces.default,
            overrides: Object.freeze(originalityApplicableFaces.overrides),
        }),
        originalityRequires: Object.freeze(originalityRequires),
        legacyReadOnlyValues: Object.freeze(legacyReadOnlyValues),
        settings: Object.freeze(settings),
    });
}

/** The exact current public vocabulary, plus explicitly segregated trusted legacy-read values. */
export const COMMUNITY_THEME_CONSTRAINTS = loadConstraintContract();

/**
 * Checks a typed setting after its JSON shape and primitive type have already been checked.
 * `allowLegacyReadOnly` is intentionally reserved for existing trusted partial Pages profiles;
 * intake documents and newly generated public profiles always use the canonical branch.
 */
export function isSemanticallyValidSetting(key, setting, { allowLegacyReadOnly = false } = {}) {
    const definition = COMMUNITY_THEME_CONSTRAINTS.settings[key];
    if (definition === undefined || !isPlainRecord(setting) || setting.type !== definition.type) return false;
    switch (definition.type) {
        case "boolean":
            return typeof setting.value === "boolean";
        case "int":
            return Number.isSafeInteger(setting.value) &&
                setting.value >= definition.min && setting.value <= definition.max;
        case "string":
            if (typeof setting.value !== "string") return false;
            if (definition.valueSet !== undefined) {
                const canonical = COMMUNITY_THEME_CONSTRAINTS.valueSets[definition.valueSet];
                return canonical.includes(setting.value) ||
                    (allowLegacyReadOnly &&
                        (COMMUNITY_THEME_CONSTRAINTS.legacyReadOnlyValues[key] ?? []).includes(setting.value));
            }
            if (definition.layerRule !== undefined) {
                return layerStackMatches(
                    COMMUNITY_THEME_CONSTRAINTS.layerRules[definition.layerRule], setting.value);
            }
            return definition.colorRule === "empty-or-uppercase-hex-rgb" &&
                HEX_RGB_OR_EMPTY.test(setting.value);
        default:
            return false;
    }
}

/**
 * Longest a public value for [key] may be.
 *
 * Every other appearance setting is one enumerated token or a hex colour and sits well inside the
 * shared 128; the background stack is a sequence of them and declares its own ceiling on its layer
 * rule. Mirrors `maxPublicTextLengthFor` on the Android side. Length is not what makes any of
 * these safe - the vocabulary check above is far stricter than a character count.
 */
export function maxSettingTextLength(key) {
    const definition = COMMUNITY_THEME_CONSTRAINTS.settings[key];
    if (definition?.layerRule !== undefined) {
        return COMMUNITY_THEME_CONSTRAINTS.layerRules[definition.layerRule].maxLength;
    }
    return MAX_SETTING_TEXT_LENGTH;
}

/** True only when a changed setting can visibly contribute to this complete face snapshot. */
export function isOriginalityApplicableSetting(key, settings, baseFace) {
    if (!ALLOWED_BASE_FACES.includes(baseFace) || !isPlainRecord(settings) ||
            COMMUNITY_THEME_CONSTRAINTS.settings[key] === undefined) {
        return false;
    }
    const configuredFaces = COMMUNITY_THEME_CONSTRAINTS.originalityApplicableFaces.overrides[key] ??
        COMMUNITY_THEME_CONSTRAINTS.originalityApplicableFaces.default;
    if (!configuredFaces.includes(baseFace)) return false;
    const requirements = COMMUNITY_THEME_CONSTRAINTS.originalityRequires[key] ?? [];
    return requirements.every(({ setting, equalsAny }) => {
        const dependent = settings[setting];
        return isPlainRecord(dependent) && equalsAny.includes(dependent.value);
    });
}

/**
 * Definition defaults from MiscPreferences.EXPORTABLE. These are needed to materialize the small
 * hand-authored Phase-1 profiles before comparing their digest with a complete submission.
 */
const DEFAULT_VALUES = Object.freeze({
    album_art_blur_radius: 35,
    album_art_dim_strength: 80,
    album_art_filter: "none",
    album_art_style: "cover",
    always_show_time: false,
    ambient_album_art_opacity: 55,
    dim_album_art: true,
    overlay_blur_radius: 35,
    screen_buttons_bg_style: "glass",
    screen_buttons_bottom_offset: 42,
    screen_buttons_curve_style: "arc",
    screen_buttons_opacity: 100,
    screen_buttons_shape: "pill",
    wear_skip_icon: "follow",
    wear_center_touch_size: 30,
    wear_transport_style: "filled",
    wear_accent_floor: "off",
    wear_accent_floor_color_mode: "album",
    wear_accent_floor_custom_color: "",
    wear_album_accent_source: "balanced",
    wear_album_art_fade: true,
    wear_aod_art_treatment: "blur",
    wear_aod_color_mode: "white",
    wear_aod_custom_color: "",
    wear_aod_intensity: 100,
    wear_aod_show_art: true,
    wear_aod_show_battery: false,
    wear_aod_show_clock: true,
    wear_aod_show_date: false,
    wear_aod_show_mini_buttons: false,
    wear_aod_show_pills: true,
    wear_aod_show_progress: true,
    wear_aod_show_track_info: true,
    wear_aod_show_transport: true,
    wear_aod_style: "follow",
    wear_artist_adaptive_contrast: true,
    wear_artist_color_mode: "follow",
    wear_artist_color_modifier: "follow",
    wear_artist_custom_color: "",
    wear_artist_desaturated: false,
    wear_artist_font: "follow",
    wear_artist_font_flex_grade: 0,
    wear_artist_font_flex_optical_size: 18,
    wear_artist_font_flex_roundness: 0,
    wear_artist_font_flex_width: 100,
    wear_artist_font_italic: false,
    wear_artist_font_opacity: 100,
    wear_artist_font_scale: 100,
    wear_artist_font_tracking: 0,
    wear_artist_font_weight: 400,
    wear_artist_text_case: "normal",
    // Empty: nobody has composed a stack, so the three legacy settings in this same profile are
    // what the recipient renders - see BackgroundLayerStack.
    wear_background_layers: "",
    wear_carousel_card_shape: "rounded",
    wear_chat_cover_shape: "circle",
    wear_chat_show_cover: true,
    wear_classic_icons_visible: true,
    wear_clock_adaptive_contrast: true,
    wear_clock_color_mode: "white",
    wear_clock_color_modifier: "follow",
    wear_clock_custom_color: "",
    wear_clock_font: "follow",
    wear_clock_font_italic: false,
    wear_clock_font_scale: 100,
    wear_clock_font_tracking: 0,
    wear_clock_font_weight: 400,
    wear_clock_font_flex_grade: 0,
    wear_clock_font_flex_optical_size: 18,
    wear_clock_font_flex_roundness: 0,
    wear_clock_font_flex_width: 100,
    wear_clock_opacity: 60,
    wear_color_hue_shift: 0,
    wear_color_modifier: "none",
    wear_color_treatment: "expressive",
    wear_dynamic_accent: true,
    wear_edge_progress_visible: true,
    wear_edge_seek_enabled: true,
    wear_expressive_seek_mode: "central",
    wear_font: "google_sans",
    wear_font_all_screens: false,
    wear_font_flex_grade: 0,
    wear_font_flex_optical_size: 18,
    wear_font_flex_roundness: 0,
    wear_font_flex_width: 100,
    wear_gestures_mode: "always",
    wear_internal_progress_visible: true,
    wear_keep_screen_on: false,
    wear_list_row_size: "normal",
    wear_lyrics_backdrop_style: "shared",
    wear_lyrics_color_mode: "follow",
    wear_lyrics_custom_color: "",
    wear_lyrics_font: "follow",
    wear_lyrics_font_flex_grade: 0,
    wear_lyrics_font_flex_optical_size: 18,
    wear_lyrics_font_flex_roundness: 0,
    wear_lyrics_font_flex_width: 100,
    wear_metadata_cover_shape: "rounded",
    wear_metadata_show_core: true,
    wear_metadata_show_cover: true,
    wear_metadata_show_credits: true,
    wear_metadata_show_identifiers: false,
    wear_metadata_show_playback: true,
    wear_metadata_show_release: true,
    wear_metadata_show_technical: true,
    wear_mini_buttons_mode: "always",
    wear_normal_color: "",
    wear_normal_color_multi: true,
    wear_note_cover_shape: "circle",
    wear_note_show_cover: true,
    wear_progress_backdrop_style: "shared",
    wear_queue_backdrop_style: "shared",
    wear_quick_panel_backdrop_style: "shared",
    wear_title_centered: false,
    wear_album_art_source: "local",
    wear_artist_text_mode: "static",
    wear_text_block_align: "follow",
    wear_text_block_position: "follow",
    wear_overlay_backdrop_style: "follow",
    wear_player_shading_intensity: "balanced",
    wear_player_shading_style: "follow",
    wear_progress_color_mode: "follow",
    wear_progress_custom_color: "",
    wear_progress_desaturated: false,
    wear_progress_gradient: true,
    wear_progress_layout: "edge",
    wear_progress_style: "solid",
    wear_quadrant_tap_flash: true,
    wear_queue_color_mode: "follow",
    wear_queue_cover_shape: "follow",
    wear_cover_shape: "follow",
    wear_queue_custom_color: "",
    wear_queue_row_shape: "follow",
    wear_queue_style: "glass",
    wear_quick_panel_color_mode: "follow",
    wear_quick_panel_custom_color: "",
    wear_quick_panel_layout: "stacked",
    wear_quick_panel_shortcut_cover: false,
    wear_quick_panel_style: "glass",
    wear_screen_theme: "default",
    wear_artist_text_bg_color_mode: "black",
    wear_artist_text_bg_custom_color: "",
    wear_artist_text_bg_opacity: 100,
    wear_artist_text_bg_style: "none",
    wear_title_text_bg_color_mode: "black",
    wear_title_text_bg_custom_color: "",
    wear_title_text_bg_opacity: 100,
    wear_title_text_bg_style: "none",
    wear_artist_outline_color_mode: "black",
    wear_artist_outline_custom_color: "",
    wear_artist_outline_style: "none",
    wear_title_outline_color_mode: "black",
    wear_title_outline_custom_color: "",
    wear_title_outline_style: "none",
    wear_artist_shadow_color_mode: "black",
    wear_artist_shadow_custom_color: "",
    wear_artist_shadow_strength: 100,
    wear_artist_shadow_style: "none",
    wear_title_shadow_color_mode: "black",
    wear_title_shadow_custom_color: "",
    wear_title_shadow_strength: 100,
    wear_title_shadow_style: "none",
    wear_seek_layout: "edge",
    wear_seek_marker: "drag",
    wear_play_icon: "follow",
    wear_pause_icon: "follow",
    wear_seek_style: "plain",
    wear_shading_color_mode: "black",
    wear_shading_custom_color: "",
    wear_show_source_icon: true,
    wear_show_track_artist: true,
    wear_countdown_title_position: "left",
    wear_countdown_artist_position: "right",
    wear_countdown_drain: true,
    wear_acoustic_strings: true,
    wear_scene_ground: true,
    wear_scene_details: true,
    wear_show_track_title: true,
    wear_show_up_next_pill: false,
    wear_source_icon_opacity: 100,
    wear_source_icon_scale: 100,
    wear_split_panel: "blur",
    wear_title_adaptive_contrast: true,
    wear_title_color_mode: "face",
    wear_title_color_modifier: "follow",
    wear_title_custom_color: "",
    wear_title_font: "follow",
    wear_title_font_flex_grade: 0,
    wear_title_font_flex_optical_size: 18,
    wear_title_font_flex_roundness: 0,
    wear_title_font_flex_width: 100,
    wear_title_font_italic: false,
    wear_title_font_opacity: 100,
    wear_title_font_scale: 100,
    wear_title_font_tracking: 0,
    wear_title_font_weight: 400,
    wear_title_text_case: "normal",
    wear_title_text_mode: "smart",
    wear_track_time_font: "follow",
    wear_track_time_font_flex_grade: 0,
    wear_track_time_font_flex_optical_size: 18,
    wear_track_time_font_flex_roundness: 0,
    wear_track_time_font_flex_width: 100,
    wear_track_time_font_italic: false,
    wear_track_time_font_opacity: 100,
    wear_track_time_font_scale: 100,
    wear_track_time_font_tracking: 0,
    wear_track_time_font_weight: 400,
    wear_track_time_mode: "always",
    wear_up_next_pill_style: "follow",
    wear_volume_backdrop_style: "shared",
    wear_volume_color_mode: "follow",
    wear_volume_custom_color: "",
    wear_volume_layout: "edge",
    wear_volume_style: "glass",
});

// Mirrors FaceScopedPreferences.ALBUM_ACCENT_FACES: the faces whose overlay surfaces default to
// the album-accent styles. Ribbon and Frame reach the same defaults through their own per-face
// maps on the Android side, so they are listed here with them rather than in this set.
const ALBUM_ACCENT_FACES = new Set([
    "expressive", "vinyl", "poster", "studio", "halo", "aurora", "eclipse", "spectrum", "material",
]);
const ALBUM_ART_DEFAULTS = Object.freeze({
    classic: "cover",
    expressive: "expressive",
    vinyl: "vinyl",
    poster: "poster",
    studio: "studio",
    halo: "halo",
    aurora: "aurora",
    eclipse: "eclipse",
    spectrum: "spectrum",
    material: "material",
    immersive: "cover",
    carousel: "expressive",
    chat: "expressive",
    split: "expressive",
    note: "hidden",
    verse: "hidden",
    metadata: "hidden",
    artist: "cover",
    ribbon: "hidden",
    frame: "hidden",
    matejdro: "cover",
    now_playing: "hidden",
    kitkat: "cover",
});

/** FaceScopedPreferences.SELF_COMPOSED_FACES: no shared mini-button row, no edge progress arc. */
const SELF_COMPOSED_FACES = new Set(["split", "verse", "ribbon", "frame", "kitkat"]);

/** FaceScopedPreferences.ALBUM_ACCENT_SURFACE_DEFAULTS, applied to the faces that ask for it. */
const ALBUM_ACCENT_SURFACE_FACES = new Set([
    ...ALBUM_ACCENT_FACES, "ribbon", "frame", "artist", "now_playing",
]);

if (SETTING_KEYS.length !== Object.keys(DEFAULT_VALUES).length ||
        SETTING_KEYS.some((key) => !Object.hasOwn(DEFAULT_VALUES, key))) {
    throw new Error("Community theme defaults do not match the setting schema");
}

/** Mirrors FaceScopedPreferences.publishedBaseDefault for the public gallery boundary. */
export function defaultSettingsForFace(baseFace) {
    if (!ALLOWED_BASE_FACES.includes(baseFace)) throw new Error("Unknown community theme base face");
    const settings = {};
    for (const key of SETTING_KEYS) {
        settings[key] = { type: SETTING_TYPES[key], value: DEFAULT_VALUES[key] };
    }

    settings.album_art_style.value = ALBUM_ART_DEFAULTS[baseFace];
    if (ALBUM_ACCENT_SURFACE_FACES.has(baseFace)) {
        settings.wear_quick_panel_style.value = "tonal";
        settings.wear_queue_style.value = "tonal";
        settings.wear_volume_style.value = "tonal";
        settings.wear_seek_style.value = "expressive";
    }
    if (SELF_COMPOSED_FACES.has(baseFace)) {
        settings.wear_mini_buttons_mode.value = "never";
        settings.wear_edge_progress_visible.value = false;
    }
    // FaceScopedPreferences.ARTIST_DEFAULTS: the arrangement the face was drawn for, expressed as
    // ordinary placement values rather than as anything the renderer special-cases.
    if (baseFace === "artist") {
        settings.wear_album_art_source.value = "artist";
        settings.wear_text_block_align.value = "start";
        settings.wear_text_block_position.value = "bottom";
        settings.wear_show_source_icon.value = true;
        settings.wear_edge_progress_visible.value = false;
    }
    if (baseFace === "now_playing") {
        settings.wear_color_treatment.value = "material_you";
        settings.wear_color_modifier.value = "none";
        settings.wear_dynamic_accent.value = true;
        settings.wear_font.value = "google_sans_flex";
        settings.wear_font_all_screens.value = true;
        settings.wear_title_font_weight.value = 600;
        settings.wear_artist_font_weight.value = 450;
        settings.wear_track_time_font.value = "google_sans_flex";
        settings.wear_track_time_font_weight.value = 550;
        settings.wear_track_time_font_scale.value = 105;
        settings.wear_track_time_mode.value = "always";
        settings.wear_accent_floor.value = "soft";
        settings.wear_transport_style.value = "filled";
        settings.wear_play_icon.value = "a";
        settings.wear_pause_icon.value = "a";
        settings.wear_skip_icon.value = "a";
        settings.wear_mini_buttons_mode.value = "always";
        settings.screen_buttons_bg_style.value = "uniform_glass";
        settings.screen_buttons_curve_style.value = "arc";
        settings.wear_edge_progress_visible.value = false;
        settings.wear_internal_progress_visible.value = false;
        settings.wear_show_source_icon.value = false;
        settings.wear_artist_color_mode.value = "normal";
        settings.wear_artist_custom_color.value = "#C4C7CB";
        settings.wear_overlay_backdrop_style.value = "horizon";
        settings.wear_queue_row_shape.value = "pill";
        settings.wear_queue_cover_shape.value = "rounded";
        settings.wear_quick_panel_style.value = "glass_tonal";
        settings.wear_quick_panel_layout.value = "stacked";
        settings.wear_up_next_pill_style.value = "dynamic";
        settings.wear_volume_layout.value = "meter";
        settings.wear_progress_layout.value = "inset";
        settings.wear_progress_style.value = "solid";
        settings.wear_progress_gradient.value = false;
        settings.wear_progress_color_mode.value = "follow";
        settings.wear_seek_style.value = "compact_pill";
        settings.wear_seek_layout.value = "timeline";
        settings.wear_aod_show_art.value = false;
        settings.wear_aod_color_mode.value = "album";
    }
    if (baseFace === "kitkat") {
        settings.wear_color_treatment.value = "normal";
        settings.wear_normal_color.value = "#33B5E5";
        settings.wear_normal_color_multi.value = false;
        settings.wear_color_modifier.value = "none";
        settings.wear_transport_style.value = "outline";
        settings.wear_play_icon.value = "d";
        settings.wear_pause_icon.value = "d";
        settings.wear_skip_icon.value = "d";
        settings.wear_font.value = "roboto";
        settings.wear_font_all_screens.value = true;
        settings.wear_title_font_weight.value = 300;
        settings.wear_artist_font_weight.value = 400;
        settings.wear_artist_color_mode.value = "normal";
        settings.wear_artist_custom_color.value = "#DDE4E8";
        settings.wear_track_time_font.value = "roboto";
        settings.wear_track_time_font_weight.value = 500;
        settings.wear_track_time_mode.value = "always";
        settings.wear_progress_color_mode.value = "follow";
        settings.wear_progress_custom_color.value = "#33B5E5";
        settings.wear_player_shading_style.value = "full_filter";
        settings.album_art_dim_strength.value = 115;
        settings.always_show_time.value = true;
        settings.wear_show_source_icon.value = false;
        settings.wear_internal_progress_visible.value = true;
        settings.wear_overlay_backdrop_style.value = "graphite";
        settings.wear_queue_style.value = "slab";
        settings.wear_queue_row_shape.value = "rounded";
        settings.wear_queue_cover_shape.value = "square";
        settings.wear_quick_panel_style.value = "slab";
        settings.wear_quick_panel_layout.value = "stacked";
        settings.wear_volume_style.value = "segments";
        settings.wear_volume_layout.value = "meter";
        settings.wear_progress_style.value = "hairline";
        settings.wear_progress_layout.value = "edge";
        settings.wear_progress_gradient.value = false;
        settings.wear_seek_style.value = "outline_square";
        settings.wear_seek_layout.value = "timeline_bottom";
        settings.screen_buttons_bg_style.value = "outline";
        settings.screen_buttons_shape.value = "rounded_rect_small";
        settings.wear_aod_show_art.value = false;
        settings.wear_aod_color_mode.value = "custom";
        settings.wear_aod_custom_color.value = "#33B5E5";
    }
    if (baseFace === "verse") settings.wear_accent_floor.value = "standard";
    if (baseFace === "split") settings.wear_show_source_icon.value = true;
    if (baseFace === "ribbon") settings.always_show_time.value = true;
    if (baseFace === "note" || baseFace === "chat") settings.wear_edge_progress_visible.value = false;
    // FaceScopedPreferences.MATEJDRO_DEFAULTS: the 2017 original's own settings, restored as
    // defaults so the tribute face arrives looking like the app it honours.
    if (baseFace === "matejdro") {
        // "normal", not the historical "custom" alias - see FaceScopedPreferences.MATEJDRO_DEFAULTS.
        settings.wear_artist_color_mode.value = "normal";
        settings.wear_artist_custom_color.value = "#FFFFFF";
        settings.wear_artist_text_mode.value = "smart";
        settings.wear_font.value = "roboto";
        settings.wear_edge_progress_visible.value = false;
        settings.wear_internal_progress_visible.value = false;
        settings.wear_mini_buttons_mode.value = "never";
        settings.wear_show_source_icon.value = false;
        settings.wear_track_time_mode.value = "never";
        settings.wear_player_shading_style.value = "full_filter";
        settings.album_art_dim_strength.value = 121;
    }
    return settings;
}
