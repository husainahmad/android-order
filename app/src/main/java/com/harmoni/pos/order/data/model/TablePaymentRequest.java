package com.harmoni.pos.order.data.model;

import java.util.List;

public class TablePaymentRequest {
    private String tableNumber;
    private int paymentId;
    private List<Integer> orderIds;

    public TablePaymentRequest(String tableNumber, int paymentId, List<Integer> orderIds) {
        this.tableNumber = tableNumber;
        this.paymentId = paymentId;
        this.orderIds = orderIds;
    }

    public String getTableNumber() { return tableNumber; }
    public int getPaymentId() { return paymentId; }
    public List<Integer> getOrderIds() { return orderIds; }
}
