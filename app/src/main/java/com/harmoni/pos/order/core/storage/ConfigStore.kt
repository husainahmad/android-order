package com.harmoni.pos.order.core.storage

interface ConfigStore {
    val defaultPort: Int
    fun host(): String
    fun port(): Int
    fun useHttps(): Boolean
    fun save(host: String, port: Int)
    fun baseUrl(): String
}
