package com.harmoni.pos.order.domain.repository

import com.harmoni.pos.order.data.model.CreateCustomerRequest
import com.harmoni.pos.order.data.model.Customer
import com.harmoni.pos.order.data.model.CustomerPage

interface CustomerRepository {
    suspend fun search(query: String, page: Int, size: Int): Result<CustomerPage>
    suspend fun create(request: CreateCustomerRequest): Result<Customer>
}
