package com.harmoni.pos.order.data.model;

import java.util.List;

public class OrderItemsRequest {
    private int orderId;
    private List<OrderDetailRequest> orderDetails;

    public OrderItemsRequest(int orderId, List<OrderDetailRequest> orderDetails) {
        this.orderId = orderId;
        this.orderDetails = orderDetails;
    }

    public int getOrderId() { return orderId; }
    public List<OrderDetailRequest> getOrderDetails() { return orderDetails; }
}
