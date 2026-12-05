package com.harmoni.pos.order.data.repository

import com.harmoni.pos.order.core.storage.DeviceStore
import com.harmoni.pos.order.data.model.DeviceConfiguration
import com.harmoni.pos.order.data.remote.MenuService
import com.harmoni.pos.order.domain.model.DeviceValidation
import com.harmoni.pos.order.domain.repository.DeviceRepository
import javax.inject.Inject

class DefaultDeviceRepository @Inject constructor(
    private val deviceStore: DeviceStore,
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
                            deviceStore.saveMode(mode)
                            DeviceValidation.QuickOrder
                        }
                        DeviceConfiguration.MODE_TABLE_ORDER -> {
                            deviceStore.saveMode(mode)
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
