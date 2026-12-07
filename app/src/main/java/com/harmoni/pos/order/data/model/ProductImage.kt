package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName

class ProductImage {
    var id: Int = 0
        private set
    @SerializedName("fileName")
    private var fileNameValue: String? = null

    /** Hosted image location. The menu service uploads to ImgBB and stores the link. */
    @SerializedName("url")
    private var urlValue: String? = null
    @SerializedName("mimeType")
    private var mimeTypeValue: String? = null

    val fileName: String get() = fileNameValue ?: ""
    val url: String get() = urlValue ?: ""
    val mimeType: String get() = mimeTypeValue ?: ""
}
