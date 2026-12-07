package com.harmoni.pos.order.util

import android.content.Context

/**
 * Receipt footer text.
 *
 * The footer follows the app language, so the ticket matches the screen the cashier
 * was just looking at. Only Latin transliterations are used, so any ESC/POS printer
 * prints them without a raster pipeline.
 */
object ReceiptLanguage {

    private val MESSAGES: Map<String, Array<String>> = linkedMapOf(
        "id" to arrayOf("Terima kasih", "Sampai jumpa"),
        "in" to arrayOf("Terima kasih", "Sampai jumpa"),
        "en" to arrayOf("Thank you", "See you"),
        "jv" to arrayOf("Matur nuwun", "Mangga rawuh"),
        "su" to arrayOf("Hatur nuhun", "Sampurasun"),
        "ban" to arrayOf("Suksma", "Matur suksma"),
        "min" to arrayOf("Tarima kasih", "Sampai jumpo"),
        "bug" to arrayOf("Kurre sumanga", "Tabe"),
        "mad" to arrayOf("Mator sakalangkong", "Sampiyan"),
        "ar" to arrayOf("Shukran", "Ila liqaa"),
        "ja" to arrayOf("Arigatou", "Mata ne"),
        "ko" to arrayOf("Kamsahamnida", "Annyeong"),
        "zh" to arrayOf("Xiexie", "Zaijian"),
        "fr" to arrayOf("Merci", "A bientot"),
        "de" to arrayOf("Danke", "Bis bald"),
        "es" to arrayOf("Gracias", "Hasta luego"),
    )

    /** Two footer lines: thank-you and see-you, in the app's language. */
    @JvmStatic
    fun footer(context: Context?): Array<String> {
        var code = LanguageManager.resolveLocale(context).language
        if (code == "id") code = "in"
        return messagesFor(code)
    }

    @JvmStatic
    fun messagesFor(code: String): Array<String> = MESSAGES[code] ?: MESSAGES.getValue("in")
}
