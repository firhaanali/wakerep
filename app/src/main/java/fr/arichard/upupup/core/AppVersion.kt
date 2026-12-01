package fr.arichard.upupup.core

import android.content.Context

/** Installed version and dotted-version comparison (used by the release notes). */
object AppVersion {

    fun current(context: Context): String = try {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "0"
    } catch (e: Exception) {
        "0"
    }

    /** True when [a] is a strictly newer dotted version than [b]. */
    fun isNewer(a: String, b: String): Boolean = compare(a, b) > 0

    /** Numeric dotted-version comparison: 1.10 > 1.9. Non-numeric parts count as 0. */
    fun compare(a: String, b: String): Int {
        // First digit run only: "7-rc1" is 7, not the digit-concatenation 71.
        fun segment(s: String) =
            s.dropWhile { !it.isDigit() }.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
        val x = a.split('.').map(::segment)
        val y = b.split('.').map(::segment)
        for (i in 0 until maxOf(x.size, y.size)) {
            val cmp = x.getOrElse(i) { 0 }.compareTo(y.getOrElse(i) { 0 })
            if (cmp != 0) return cmp
        }
        return 0
    }
}
