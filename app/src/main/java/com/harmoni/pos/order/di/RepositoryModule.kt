package com.harmoni.pos.order.di

import com.harmoni.pos.order.core.storage.ConfigStore
import com.harmoni.pos.order.core.storage.DeviceStore
import com.harmoni.pos.order.core.storage.TokenStore
import com.harmoni.pos.order.data.local.SharedPrefsConfigStore
import com.harmoni.pos.order.data.local.SharedPrefsDeviceStore
import com.harmoni.pos.order.data.local.SharedPrefsTokenStore
import com.harmoni.pos.order.data.repository.DefaultAuthRepository
import com.harmoni.pos.order.data.repository.DefaultCustomerRepository
import com.harmoni.pos.order.data.repository.DefaultDeviceRepository
import com.harmoni.pos.order.data.repository.DefaultMenuRepository
import com.harmoni.pos.order.data.repository.DefaultOrderRepository
import com.harmoni.pos.order.data.repository.DefaultRecommendationRepository
import com.harmoni.pos.order.data.repository.DefaultTableRepository
import com.harmoni.pos.order.domain.repository.AuthRepository
import com.harmoni.pos.order.domain.repository.CustomerRepository
import com.harmoni.pos.order.domain.repository.DeviceRepository
import com.harmoni.pos.order.domain.repository.MenuRepository
import com.harmoni.pos.order.domain.repository.OrderRepository
import com.harmoni.pos.order.domain.repository.RecommendationRepository
import com.harmoni.pos.order.domain.repository.TableRepository
import com.harmoni.pos.order.util.AndroidStringProvider
import com.harmoni.pos.order.util.StringProvider
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    abstract fun bindAuthRepository(impl: DefaultAuthRepository): AuthRepository

    @Binds
    abstract fun bindDeviceRepository(impl: DefaultDeviceRepository): DeviceRepository

    @Binds
    abstract fun bindOrderRepository(impl: DefaultOrderRepository): OrderRepository

    @Binds
    abstract fun bindTableRepository(impl: DefaultTableRepository): TableRepository

    @Binds
    abstract fun bindRecommendationRepository(
        impl: DefaultRecommendationRepository,
    ): RecommendationRepository

    @Binds
    abstract fun bindMenuRepository(impl: DefaultMenuRepository): MenuRepository

    @Binds
    abstract fun bindCustomerRepository(impl: DefaultCustomerRepository): CustomerRepository

    @Binds
    abstract fun bindTokenStore(impl: SharedPrefsTokenStore): TokenStore

    @Binds
    abstract fun bindConfigStore(impl: SharedPrefsConfigStore): ConfigStore

    @Binds
    abstract fun bindDeviceStore(impl: SharedPrefsDeviceStore): DeviceStore

    @Binds
    abstract fun bindStringProvider(impl: AndroidStringProvider): StringProvider
}
