package com.harmoni.pos.order.di

import com.harmoni.pos.order.data.remote.ApiClient
import com.harmoni.pos.order.data.remote.AuthService
import com.harmoni.pos.order.data.remote.CustomerService
import com.harmoni.pos.order.data.remote.MenuService
import com.harmoni.pos.order.data.remote.OrderService
import com.harmoni.pos.order.data.remote.RecommendationService
import com.harmoni.pos.order.data.remote.TableService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    fun provideAuthService(): AuthService = ApiClient.authService()

    @Provides
    fun provideMenuService(): MenuService = ApiClient.menuService()

    @Provides
    fun provideOrderService(): OrderService = ApiClient.orderService()

    @Provides
    fun provideTableService(): TableService = ApiClient.tableService()

    @Provides
    fun provideRecommendationService(): RecommendationService = ApiClient.recommendationService()

    @Provides
    fun provideCustomerService(): CustomerService = ApiClient.customerService()
}
