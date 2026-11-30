package com.harmoni.pos.order.data.model;

import java.util.List;

public class TableDiscountRequest {
    private String tableNumber;
    private double discountTotal;
    private List<Integer> orderIds;

    public TableDiscountRequest(String tableNumber, double discountTotal, List<Integer> orderIds) {
        this.tableNumber = tableNumber;
        this.discountTotal = discountTotal;
        this.orderIds = orderIds;
    }

    public String getTableNumber() { return tableNumber; }
    public double getDiscountTotal() { return discountTotal; }
    public List<Integer> getOrderIds() { return orderIds; }
}
