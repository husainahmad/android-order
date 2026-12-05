package com.harmoni.pos.order.ui.orderform

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.harmoni.pos.order.R
import com.harmoni.pos.order.data.model.CreateCustomerRequest
import com.harmoni.pos.order.data.model.Customer
import com.harmoni.pos.order.data.repository.toUserMessage
import com.harmoni.pos.order.domain.repository.CustomerRepository
import com.harmoni.pos.order.util.PhoneUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CustomerPickerUiState(
    val query: String = "",
    val results: List<Customer> = emptyList(),
    val status: String = "",
    val searching: Boolean = false,
    val registering: Boolean = false,
    val selectedCustomer: Customer? = null,
)

@HiltViewModel
class CustomerPickerViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val customerRepository: CustomerRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(
        CustomerPickerUiState(status = context.getString(R.string.customer_search_prompt)),
    )
    val state: StateFlow<CustomerPickerUiState> = _state.asStateFlow()

    private var searchJob: Job? = null

    fun onQueryChange(value: String) {
        _state.update { it.copy(query = value) }
        searchJob?.cancel()
        val query = value.trim()
        if (query.length < 2) {
            _state.update {
                it.copy(
                    results = emptyList(),
                    searching = false,
                    status = context.getString(R.string.customer_search_prompt),
                )
            }
            return
        }
        searchJob = viewModelScope.launch {
            delay(300)
            search(query)
        }
    }

    private suspend fun search(query: String) {
        _state.update { it.copy(searching = true, status = "Searching…") }
        customerRepository.search(query, 0, 20).fold(
            onSuccess = { page ->
                val results = page.content
                _state.update {
                    it.copy(
                        results = results,
                        searching = false,
                        status = if (results.isEmpty()) {
                            context.getString(R.string.customer_no_results)
                        } else {
                            ""
                        },
                    )
                }
            },
            onFailure = { throwable ->
                _state.update {
                    it.copy(
                        searching = false,
                        status = throwable.toUserMessage(
                            context.getString(R.string.customer_search_failed),
                            silentAuth = false,
                        ) ?: context.getString(R.string.customer_search_failed),
                    )
                }
            },
        )
    }

    fun register(name: String, phone: String, email: String) {
        val trimmedName = name.trim()
        val trimmedPhone = phone.trim()
        val trimmedEmail = email.trim()
        if (trimmedName.isEmpty()) {
            _state.update { it.copy(status = context.getString(R.string.customer_name_required)) }
            return
        }
        if (trimmedPhone.isNotEmpty() && !PhoneUtils.isValid(trimmedPhone)) {
            _state.update { it.copy(status = context.getString(R.string.customer_phone_invalid)) }
            return
        }
        _state.update { it.copy(registering = true, status = "Registering…") }
        viewModelScope.launch {
            val request = CreateCustomerRequest(
                trimmedName,
                trimmedPhone,
                trimmedEmail.ifEmpty { null },
            )
            customerRepository.create(request).fold(
                onSuccess = { customer ->
                    _state.update {
                        it.copy(registering = false, selectedCustomer = customer)
                    }
                },
                onFailure = { throwable ->
                    _state.update {
                        it.copy(
                            registering = false,
                            status = throwable.toUserMessage(
                                context.getString(R.string.customer_register_failed),
                                silentAuth = false,
                            ) ?: context.getString(R.string.customer_register_failed),
                        )
                    }
                },
            )
        }
    }

    fun select(customer: Customer) {
        _state.update { it.copy(selectedCustomer = customer) }
    }

    fun consumeSelection() {
        _state.update { it.copy(selectedCustomer = null) }
    }
}
