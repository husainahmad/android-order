package com.harmoni.pos.order.data.local

import com.harmoni.pos.order.core.storage.ConfigStore
import com.harmoni.pos.order.data.remote.ConfigManager
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SharedPrefsConfigStore @Inject constructor() : ConfigStore {

    override val defaultPort: Int = ConfigManager.DEFAULT_PORT

    override fun host(): String = ConfigManager.getHost()

    override fun port(): Int = ConfigManager.getPort()

    override fun useHttps(): Boolean = ConfigManager.isUseHttps()

    override fun save(host: String, port: Int) = ConfigManager.save(host, port)

    override fun baseUrl(): String = ConfigManager.getBaseOrder()
}
