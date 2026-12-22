/*
 * OneCraft — OpenTune i18n String Translator Bridge (Batch 1 of 3)
 * Passes English UI copy through unchanged until multi-locale tables are wired in Batch 2/3.
 */
package com.tanmaydatta.onecraft.i18n

import android.content.Context

object Tr {
    fun use(strings: Map<String, String>) {
        active = strings
    }

    @Volatile
    var language: String = ""
        private set

    fun use(
        @Suppress("UNUSED_PARAMETER") context: Context,
        tag: String,
    ) {
        language = tag
        active = emptyMap()
    }

    @Volatile
    private var active: Map<String, String> = emptyMap()

    fun t(text: String): String = active[text] ?: text

    fun f(template: String, vararg args: Any?): String {
        var out = t(template)
        args.forEachIndexed { index, value ->
            out = out.replace("{$index}", value?.toString().orEmpty())
        }
        return out
    }
}
