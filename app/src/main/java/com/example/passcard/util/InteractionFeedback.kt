package com.example.passcard.util

import android.content.Context
import android.view.SoundEffectConstants
import android.view.View

private const val PREFS_NAME = "repasscard_prefs"
private const val KEY_SOUND_ENABLED = "sound_enabled"

fun View.playPassCardClick() {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    if (prefs.getBoolean(KEY_SOUND_ENABLED, true)) {
        playSoundEffect(SoundEffectConstants.CLICK)
    }
}
