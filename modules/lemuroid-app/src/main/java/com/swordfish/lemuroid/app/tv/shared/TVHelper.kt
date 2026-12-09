package com.swordfish.lemuroid.app.tv.shared

import android.app.UiModeManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration

object TVHelper {
    fun isSAFSupported(context: Context): Boolean {
        val packageManager = context.packageManager

        val isStandardHardware =
            listOf(
                !isTV(context),
                !packageManager.hasSystemFeature("android.hardware.type.watch"),
                !packageManager.hasSystemFeature("android.hardware.type.automotive"),
            ).all { it }

        // Lemuroid-S: many TVs have no folder picker at all; check that one exists. TVs that have one
        // (even on Android 7) get the phone setup: the Lemuroid-S and ROMs folders can each go on the
        // device's own storage or a USB drive.
        val hasFolderPicker =
            Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).resolveActivity(packageManager) != null

        return isStandardHardware || hasFolderPicker
    }

    /**
     * Lemuroid-S: also true on TVs that aren't certified Android TV / Google TV (plain Android on a TV):
     * they often lack the television feature, but run in TV mode, have the leanback feature or have
     * no touchscreen at all.
     */
    fun isTV(context: Context): Boolean {
        val packageManager = context.packageManager
        val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        val noTouch =
            !packageManager.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN) &&
                !packageManager.hasSystemFeature(PackageManager.FEATURE_FAKETOUCH)
        return packageManager.hasSystemFeature("android.hardware.type.television") ||
            packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK) ||
            uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION ||
            noTouch
    }
}
