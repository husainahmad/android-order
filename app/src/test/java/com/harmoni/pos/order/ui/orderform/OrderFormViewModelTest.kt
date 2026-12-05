package com.harmoni.pos.order.ui.orderform

import com.google.gson.Gson
import com.harmoni.pos.order.data.model.Product
import com.harmoni.pos.order.data.model.Sku
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class OrderFormViewModelTest {

    private val gson = Gson()

    @Test
    fun ensureActiveTabCreatesFirstOrder() {
        val vm = newOrderFormViewModel()
        vm.ensureActiveTab()

        assertEquals(1, vm.tabsFlow.value.size)
        assertEquals("Order#001", vm.getActiveTab()!!.label)
        assertEquals(1, vm.getActiveTab()!!.id)
        assertEquals(1, vm.activeTabFlow.value?.id)
    }

    @Test
    fun createNewTabAddsNumberedTabsAndActivatesNewest() {
        val vm = newOrderFormViewModel()
        vm.ensureActiveTab()
        vm.createNewTab()
        vm.createNewTab()

        val tabs = vm.tabsFlow.value
        assertEquals(3, tabs.size)
        assertEquals("Order#001", tabs[0].label)
        assertEquals("Order#002", tabs[1].label)
        assertEquals("Order#003", tabs[2].label)
        assertEquals(3, vm.getActiveTab()!!.id)
        assertEquals(3, vm.activeTabIdFlow.value)
    }

    @Test
    fun eachTabKeepsItsOwnCart() {
        val vm = newOrderFormViewModel()
        vm.ensureActiveTab()
        vm.createNewTab()

        val hazelnut = product(1, "Hazelnut", 1)
        val hot = sku(11, "Hot Regular", 17000.0)

        vm.switchTab(1)
        vm.addToCart(hazelnut, hot)
        vm.addToCart(hazelnut, hot)
        assertEquals(1, vm.cartFlow.value.size)
        assertEquals(2, vm.cartFlow.value[0].quantity)
        assertEquals(34000.0, vm.getSubtotal(), 0.001)

        vm.switchTab(2)
        assertNotNull(vm.cartFlow.value)
        assertEquals(0, vm.cartFlow.value.size)
        assertEquals(0.0, vm.getSubtotal(), 0.001)

        vm.switchTab(1)
        assertEquals(1, vm.cartFlow.value.size)
        assertEquals(34000.0, vm.getSubtotal(), 0.001)
    }

    @Test
    fun eachTabKeepsItsOwnCustomerDiscountRemark() {
        val vm = newOrderFormViewModel()
        vm.ensureActiveTab()
        vm.createNewTab()

        vm.switchTab(1)
        vm.setCustomer("Budi")
        vm.setDiscount("1000")
        vm.setRemark("no ice")
        vm.setOrderType(3)

        vm.switchTab(2)
        vm.setCustomer("Sari")

        vm.switchTab(1)
        assertEquals("Budi", vm.getActiveTab()!!.customer)
        assertEquals("1000", vm.getActiveTab()!!.discount)
        assertEquals("no ice", vm.getActiveTab()!!.remark)
        assertEquals(3, vm.getActiveTab()!!.orderType)
        assertEquals(1000.0, vm.getActiveDiscount(), 0.001)
        assertEquals("Budi", vm.activeTabFlow.value?.customer)
        assertEquals(3, vm.activeTabFlow.value?.orderType)

        vm.switchTab(2)
        assertEquals("Sari", vm.getActiveTab()!!.customer)
        assertEquals("0", vm.getActiveTab()!!.discount)
        assertEquals(1, vm.activeTabFlow.value?.orderType)
    }

    @Test
    fun removeActiveTabMovesToNextTabOrReturnsMinusOne() {
        val vm = newOrderFormViewModel()
        vm.ensureActiveTab()
        vm.createNewTab()
        vm.createNewTab()
        vm.switchTab(2)

        var next = vm.removeActiveTab()
        assertEquals(3, next)
        assertEquals(2, vm.tabsFlow.value.size)
        assertEquals(3, vm.getActiveTab()!!.id)

        next = vm.removeActiveTab()
        assertEquals(1, next)
        assertEquals(1, vm.tabsFlow.value.size)
        assertEquals(1, vm.getActiveTab()!!.id)

        next = vm.removeActiveTab()
        assertEquals(-1, next)
        assertEquals(0, vm.tabsFlow.value.size)
        assertNull(vm.getActiveTab())
        assertNull(vm.activeTabFlow.value)
    }

    @Test
    fun removeActiveTabClearsConfirmedOrder() {
        val vm = newOrderFormViewModel()
        vm.ensureActiveTab()
        vm.removeActiveTab()
        assertNull(vm.confirmedOrderFlow.value)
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
}
