package com.harmoni.pos.order.util

/**
 * Phone handling shared by the customer search box and the register form. The backend
 * keys customers on their exact phone string, so the same input is normalised in one
 * place rather than several.
 */
object PhoneUtils {

    /** Digits only, which is the form the search retries with when a formatted number fails. */
    @JvmStatic
    fun digits(value: String?): String {
        if (value == null) return ""
        val sb = StringBuilder()
        for (c in value.toCharArray()) {
            if (Character.isDigit(c)) sb.append(c)
        }
        return sb.toString()
    }

    /** Whether the input is long enough to be worth a round trip. */
    @JvmStatic
    fun isSearchable(value: String?): Boolean = digits(value).length >= 3

    /** Mirrors the customer service's rule: 5-30 characters from the phone alphabet. */
    @JvmStatic
    fun isValid(value: String?): Boolean {
        if (value == null) return false
        val trimmed = value.trim()
        if (trimmed.length < 5 || trimmed.length > 30) return false
        for (c in trimmed.toCharArray()) {
            if (!(Character.isDigit(c) || c == '+' || c == '-' || c == '(' || c == ')' || c == ' ')) {
                return false
            }
        }
        return true
    }
}
