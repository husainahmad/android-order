package com.harmoni.pos.order.data.repository

import android.content.Context
import com.harmoni.pos.order.data.model.DeviceConfiguration
import com.harmoni.pos.order.data.remote.DeviceModeManager
import com.harmoni.pos.order.data.remote.MenuService
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

sealed interface DeviceValidation {
    data object QuickOrder : DeviceValidation
    data class TableOrder(val tableIds: List<Int>) : DeviceValidation
    data class Unsupported(val mode: String) : DeviceValidation
    data object MissingAddress : DeviceValidation
    data class Failure(
        val httpCode: Int?,
        val detail: String,
        val promptForAddress: Boolean,
    ) : DeviceValidation
}

interface DeviceRepository {
    suspend fun validate(address: String): DeviceValidation
}

class DefaultDeviceRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val menuService: MenuService,
) : DeviceRepository {

    override suspend fun validate(address: String): DeviceValidation {
        if (address.isBlank()) return DeviceValidation.MissingAddress
        return menuService.deviceConfiguration(address)
            .awaitResult()
            .fold(
                onSuccess = { body ->
                    val configuration = body.getData()
                        ?: return@fold DeviceValidation.Failure(null, "", false)
                    val mode = configuration.resolveMode()
                    when (mode) {
                        DeviceConfiguration.MODE_QUICK_ORDER -> {
                            DeviceModeManager.save(mode)
                            DeviceValidation.QuickOrder
                        }
                        DeviceConfiguration.MODE_TABLE_ORDER -> {
                            DeviceModeManager.save(mode)
                            DeviceValidation.TableOrder(configuration.getTableIds())
                        }
                        else -> DeviceValidation.Unsupported(mode)
                    }
                },
                onFailure = { throwable ->
                    when (throwable) {
                        is ApiException -> DeviceValidation.Failure(
                            httpCode = throwable.code,
                            detail = throwable.message.orEmpty(),
                            promptForAddress = throwable.code == 400 || throwable.code == 404,
                        )
                        else -> DeviceValidation.Failure(
                            httpCode = null,
                            detail = throwable.message.orEmpty(),
                            promptForAddress = false,
                        )
                    }
                },
            )
    }
}
