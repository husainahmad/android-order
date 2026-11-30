package com.harmoni.pos.order.data.model;

import com.google.gson.annotations.SerializedName;

import java.util.Collections;
import java.util.List;

public class TableOrdersResponse {
    @SerializedName("orders")
    private List<Order> orders;

    @SerializedName("runningTotal")
    private double runningTotal;

    public List<Order> getOrders() {
        return orders == null ? Collections.emptyList() : orders;
    }

    public double getRunningTotal() { return runningTotal; }
}
