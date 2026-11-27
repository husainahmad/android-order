package com.harmoni.pos.order.data.model;

import com.google.gson.annotations.SerializedName;

import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class DeviceConfiguration {

    public static final String MODE_CASHIER_POS = "CASHIER_POS";
    public static final String MODE_TABLE_ORDER = "TABLE_ORDER";
    public static final String MODE_SELF_ORDER_KIOSK = "SELF_ORDER_KIOSK";
    public static final String MODE_QUICK_ORDER = "QUICK_ORDER";

    @SerializedName("deviceMode")
    private String deviceMode;
    private List<String> payments;
    @SerializedName("orderTypes")
    private List<String> orderTypes;
    @SerializedName("tableIds")
    private List<Integer> tableIds;
    private String label;

    public List<String> getPayments() {
        return payments == null ? Collections.<String>emptyList() : payments;
    }

    public List<String> getOrderTypes() {
        return orderTypes == null ? Collections.<String>emptyList() : orderTypes;
    }

    public List<Integer> getTableIds() {
        return tableIds == null ? Collections.<Integer>emptyList() : tableIds;
    }

    public String getLabel() {
        return label == null ? "" : label;
    }

    public String getDeviceMode() {
        return deviceMode == null ? "" : deviceMode.trim();
    }

    public String resolveMode() {
        String explicit = getDeviceMode();
        if (!explicit.isEmpty()) {
            return explicit.toUpperCase(Locale.ROOT);
        }
        if (!getLabel().isEmpty()) {
            return MODE_QUICK_ORDER;
        }
        if (!getPayments().isEmpty()) {
            return MODE_CASHIER_POS;
        }
        if (!getTableIds().isEmpty()) {
            return MODE_TABLE_ORDER;
        }
        if (!getOrderTypes().isEmpty()) {
            return MODE_SELF_ORDER_KIOSK;
        }
        return "";
    }

    public boolean isQuickOrder() {
        return MODE_QUICK_ORDER.equals(resolveMode());
    }
}
