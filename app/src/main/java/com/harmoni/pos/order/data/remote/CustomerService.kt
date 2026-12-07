package com.harmoni.pos.order.data.remote

import com.harmoni.pos.order.data.model.CreateCustomerRequest
import com.harmoni.pos.order.data.model.Customer
import com.harmoni.pos.order.data.model.CustomerPage
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

/**
 * Customer service endpoints. Unlike the menu/order services these answer with the
 * resource directly rather than the `{ data: ... }` envelope.
 */
interface CustomerService {

    @GET("api/v1/customers")
    fun searchCustomers(
        @Query("search") search: String,
        @Query("page") page: Int,
        @Query("size") size: Int,
    ): Call<CustomerPage>

    @POST("api/v1/customers")
    fun createCustomer(@Body request: CreateCustomerRequest): Call<Customer>
}
