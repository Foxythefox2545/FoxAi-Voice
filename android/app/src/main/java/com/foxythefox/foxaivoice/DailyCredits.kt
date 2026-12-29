package com.foxythefox.foxaivoice

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Local demo quota only. Credits are not money and are not connected to a model provider.
 * The allowance resets automatically at the start of each device-local calendar day.
 */
object DailyCredits {
    private const val DAILY_ALLOWANCE = 100
    private const val PREFS = "foxai_credits"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    @Synchronized
    private fun refreshDay(context: Context) {
        val p = prefs(context)
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        if (p.getString("day", null) != today) {
            p.edit().putString("day", today).putInt("remaining", DAILY_ALLOWANCE).apply()
        }
    }

    @Synchronized
    fun remaining(context: Context): Int {
        refreshDay(context)
        return prefs(context).getInt("remaining", DAILY_ALLOWANCE)
    }

    fun costFor(model: File?): Int = costForBytes(model?.length() ?: 0L)

    fun costForBytes(bytes: Long): Int = when {
        bytes <= 0L -> 2
        bytes >= 1_000_000_000L -> 5
        bytes >= 600_000_000L -> 3
        else -> 1
    }

    @Synchronized
    fun spend(context: Context, amount: Int): Boolean {
        refreshDay(context)
        val p = prefs(context)
        val current = p.getInt("remaining", DAILY_ALLOWANCE)
        if (amount < 1 || current < amount) return false
        p.edit().putInt("remaining", current - amount).apply()
        return true
    }

    fun allowance(): Int = DAILY_ALLOWANCE
}
