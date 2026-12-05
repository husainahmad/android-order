package com.harmoni.pos.order.di

import com.harmoni.pos.order.core.printer.ReceiptFormatter
import com.harmoni.pos.order.core.printer.ReceiptPrinter
import com.harmoni.pos.order.data.printer.AndroidReceiptFormatter
import com.harmoni.pos.order.data.printer.AndroidReceiptPrinter
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class PrinterModule {

    @Binds
    @Singleton
    abstract fun bindReceiptPrinter(impl: AndroidReceiptPrinter): ReceiptPrinter

    @Binds
    @Singleton
    abstract fun bindReceiptFormatter(impl: AndroidReceiptFormatter): ReceiptFormatter
}
