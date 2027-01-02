package com.svartifoss.snfell.view

import android.animation.ValueAnimator
import android.content.Context
import android.os.Build
import android.provider.Settings

/** Whether the person left Android's animations on: "Remove animations" and battery saver turn
 *  them off, and what moves by itself then has to stand still. */
internal fun animationsEnabled(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ValueAnimator.areAnimatorsEnabled()
        } else {
            Settings.Global.getFloat(
                    context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
        }
