package com.example.utils

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent

object ShareUtils {
    const val RAZIB_PLACE_SHARE_URL =
        "https://ais-pre-wbk7aqp5f2glbshlxc454q-283553790831.europe-west3.run.app"

    fun buildUserAppShareText(inviterName: String? = null): String {
        val fromPart = if (!inviterName.isNullOrBlank()) " by $inviterName" else ""
        return "Join RAZIB PLACE$fromPart! Open the link below to create your player account, verify your profile, play 25+ games & claim 500 welcome coins:\n$RAZIB_PLACE_SHARE_URL"
    }

    fun copyLink(context: Context, link: String = RAZIB_PLACE_SHARE_URL) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("RAZIB PLACE Link", link))
    }

    fun shareUserAppLink(context: Context, inviterName: String? = null) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Join RAZIB PLACE")
            putExtra(Intent.EXTRA_TEXT, buildUserAppShareText(inviterName))
        }
        val chooser = Intent.createChooser(sendIntent, "Share RAZIB PLACE Link")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }
}
