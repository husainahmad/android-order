package com.harmoni.pos.order.data.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.google.gson.Gson;

import org.junit.Test;

import java.util.Arrays;

public class DeviceConfigurationTest {

    private final Gson gson = new Gson();

    @Test
    public void decodesKnownDeviceConfigurationFields() {
        DeviceConfiguration configuration = gson.fromJson(
                "{\"deviceMode\":\"CASHIER_POS\",\"payments\":[\"CASH\"],\"orderTypes\":[\"DINE_IN\"],"
                        + "\"tableIds\":[3,7],\"label\":\"Tablet 1\"}",
                DeviceConfiguration.class);

        assertEquals(Arrays.asList("CASH"), configuration.getPayments());
        assertEquals(Arrays.asList("DINE_IN"), configuration.getOrderTypes());
        assertEquals(Arrays.asList(3, 7), configuration.getTableIds());
        assertEquals("Tablet 1", configuration.getLabel());
        assertEquals("CASHIER_POS", configuration.getDeviceMode());
        assertEquals(DeviceConfiguration.MODE_CASHIER_POS, configuration.resolveMode());
        assertFalse(configuration.isQuickOrder());
    }

    @Test
    public void missingFieldsDefaultToEmpty() {
        DeviceConfiguration configuration = gson.fromJson("{}", DeviceConfiguration.class);

        assertTrue(configuration.getPayments().isEmpty());
        assertTrue(configuration.getOrderTypes().isEmpty());
        assertTrue(configuration.getTableIds().isEmpty());
        assertEquals("", configuration.getLabel());
        assertEquals("", configuration.getDeviceMode());
        assertEquals("", configuration.resolveMode());
        assertFalse(configuration.isQuickOrder());
    }

    @Test
    public void quickOrderModeIsDetectedFromExplicitField() {
        DeviceConfiguration configuration = gson.fromJson(
                "{\"deviceMode\":\"QUICK_ORDER\",\"label\":\"Counter\"}", DeviceConfiguration.class);

        assertEquals(DeviceConfiguration.MODE_QUICK_ORDER, configuration.resolveMode());
        assertTrue(configuration.isQuickOrder());
    }

    @Test
    public void quickOrderModeIsInferredWhenFieldIsMissing() {
        DeviceConfiguration configuration = gson.fromJson(
                "{\"label\":\"Counter\"}", DeviceConfiguration.class);

        assertEquals(DeviceConfiguration.MODE_QUICK_ORDER, configuration.resolveMode());
        assertTrue(configuration.isQuickOrder());
    }

    @Test
    public void explicitModeTakesPrecedenceOverConfigurationShape() {
        DeviceConfiguration configuration = gson.fromJson(
                "{\"deviceMode\":\"TABLE_ORDER\",\"label\":\"Counter\"}", DeviceConfiguration.class);

        assertEquals(DeviceConfiguration.MODE_TABLE_ORDER, configuration.resolveMode());
        assertFalse(configuration.isQuickOrder());
    }
}
