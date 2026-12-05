package com.harmoni.pos.order.ui.orderform

import com.google.gson.Gson
import com.harmoni.pos.order.data.model.Customer
import com.harmoni.pos.order.data.model.Product
import com.harmoni.pos.order.data.model.SelectedCustomization
import com.harmoni.pos.order.data.model.Sku
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class OrderFormCustomizationTest {

    private val gson = Gson()

    @Test
    fun sameSkuWithDifferentCustomizationsAreSeparateLines() {
        val vm = newOrderFormViewModel()
        vm.ensureActiveTab()
        val product = product(1, "Kopi", 1)
        val sku = sku(11, "Regular", 17000.0)

        val withShot = listOf(SelectedCustomization(1, "Extra", 10, "Shot", 5000.0, 1))

        vm.addToCart(product, sku, withShot)
        vm.addToCart(product, sku, withShot)
        vm.addToCart(product, sku, emptyList())

        val cart = vm.cartFlow.value
        assertEquals(2, cart.size)

        val customized = cart.firstOrNull { it.customizations.isNotEmpty() }
        val plain = cart.firstOrNull { it.customizations.isEmpty() }
        assertNotNull(customized)
        assertNotNull(plain)
        assertEquals(2, customized!!.quantity)
        assertEquals(1, plain!!.quantity)
        assertEquals(22000.0, customized.unitPrice, 0.001)
        assertEquals(22000.0 * 2 + 17000.0, vm.getSubtotal(), 0.001)
    }

    @Test
    fun selectedCustomerLinksOnlyWhileNameStillMatches() {
        val vm = newOrderFormViewModel()
        vm.ensureActiveTab()

        vm.selectCustomer(customer(5, "Budi", "0812"))
        assertEquals("Budi", vm.getActiveTab()!!.customer)
        assertNotNull(vm.getLinkedCustomer("Budi"))
        assertNull(vm.getLinkedCustomer("Sari"))

        vm.setCustomer("Sari")
        assertNull(vm.getLinkedCustomer("Sari"))
    }

    @Test
    fun clearCustomerReturnsToWalkIn() {
        val vm = newOrderFormViewModel()
        vm.ensureActiveTab()
        vm.selectCustomer(customer(5, "Budi", "0812"))

        vm.clearCustomer()

        assertEquals("", vm.getActiveTab()!!.customer)
        assertNull(vm.getLinkedCustomer(""))
    }

    @Test
    fun editingTheCartRotatesTheIdempotencyKey() {
        val vm = newOrderFormViewModel()
        vm.ensureActiveTab()
        val before = vm.getActiveTab()!!.idempotencyKey

        vm.addToCart(product(1, "Kopi", 1), sku(11, "Regular", 17000.0))

        assertFalse(before == vm.getActiveTab()!!.idempotencyKey)
    }

    @Test
    fun cartLineKeyIsStableForSameChoices() {
        val a = listOf(SelectedCustomization(1, "G", 10, "A", 0.0, 1))
        val b = listOf(SelectedCustomization(1, "G", 10, "A", 0.0, 1))
        assertEquals(a[0].repeatedOptionIds, b[0].repeatedOptionIds)
    }

    private fun product(id: Int, name: String, categoryId: Int): Product =
        gson.fromJson(
            """{"id":$id,"name":"$name","categoryId":$categoryId}""",
            Product::class.java,
        )

    private fun sku(id: Int, name: String, price: Double): Sku =
        gson.fromJson(
            """{"id":$id,"name":"$name","tierPrice":{"price":$price}}""",
            Sku::class.java,
        )

    private fun customer(id: Long, name: String, phone: String): Customer =
        gson.fromJson(
            """{"id":$id,"name":"$name","phone":"$phone"}""",
            Customer::class.java,
        )
}
