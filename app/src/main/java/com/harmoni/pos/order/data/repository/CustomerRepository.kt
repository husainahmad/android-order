package com.harmoni.pos.order.data.repository

import com.harmoni.pos.order.data.model.CreateCustomerRequest
import com.harmoni.pos.order.data.model.Customer
import com.harmoni.pos.order.data.model.CustomerPage
import com.harmoni.pos.order.data.remote.CustomerService
import com.harmoni.pos.order.domain.repository.CustomerRepository
import javax.inject.Inject

class DefaultCustomerRepository @Inject constructor(
    private val customerService: CustomerService,
) : CustomerRepository {

    override suspend fun search(query: String, page: Int, size: Int): Result<CustomerPage> =
        customerService.searchCustomers(query, page, size).awaitResult()

    override suspend fun create(request: CreateCustomerRequest): Result<Customer> =
        customerService.createCustomer(request).awaitResult()
}
