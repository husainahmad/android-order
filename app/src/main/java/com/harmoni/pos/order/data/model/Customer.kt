package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName

/**
 * A customer as the customer service returns it. {@code id} is what an order carries in
 * {@code customerId} so the sale can be traced back to a real person rather than a name
 * typed at the till.
 */
class Customer {
    @SerializedName("id")
    var id: Long = 0
        private set
    @SerializedName("name")
    private var nameRaw: String? = null
    @SerializedName("phone")
    private var phoneRaw: String? = null
    @SerializedName("email")
    private var emailRaw: String? = null
    @SerializedName("createdAt")
    private var createdAtRaw: String? = null
    @SerializedName("updatedAt")
    private var updatedAtRaw: String? = null

    val name: String get() = nameRaw ?: ""
    val phone: String get() = phoneRaw ?: ""
    val email: String get() = emailRaw ?: ""
    val createdAt: String get() = createdAtRaw ?: ""
    val updatedAt: String get() = updatedAtRaw ?: ""

    val nameValue: String get() = name.trim()
    val phoneValue: String get() = phone.trim()
    val emailValue: String get() = email.trim()

    /** What a cashier recognises a customer by: name, then phone, then id. */
    val displayName: String
        get() {
            if (nameValue.isNotEmpty()) return nameValue
            if (phoneValue.isNotEmpty()) return phoneValue
            return "Customer #$id"
        }
}
