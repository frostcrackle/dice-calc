package io.github.frostcrackle.dicecalc.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

fun openAppInfo(context: Context) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.parse("package:${context.packageName}")
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}
