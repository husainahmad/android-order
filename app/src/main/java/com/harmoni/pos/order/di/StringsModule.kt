package com.harmoni.pos.order.di

import com.harmoni.pos.order.core.strings.StringResolver
import com.harmoni.pos.order.data.strings.AndroidStringResolver
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class StringsModule {

    @Binds
    @Singleton
    abstract fun bindStringResolver(impl: AndroidStringResolver): StringResolver
}
