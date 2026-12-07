package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName

/** The paged envelope {@code GET /api/v1/customers} answers with. */
class CustomerPage {
    @SerializedName("content")
    private var contentValue: List<Customer>? = null
    @SerializedName("totalElements")
    private var totalElementsValue: Long? = null
    @SerializedName("totalPages")
    private var totalPagesValue: Int? = null
    @SerializedName("page")
    private var pageValue: Int? = null
    @SerializedName("size")
    private var sizeValue: Int? = null

    val content: List<Customer> get() = contentValue ?: emptyList()
    val totalElements: Long get() = totalElementsValue ?: 0L
    val totalPages: Int get() = totalPagesValue ?: 0
    val page: Int get() = pageValue ?: 0
    val size: Int get() = sizeValue ?: 0
}
