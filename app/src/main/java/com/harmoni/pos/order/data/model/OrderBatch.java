package com.harmoni.pos.order.data.model;

import java.io.Serializable;

public class OrderBatch implements Serializable {
    private Integer id;
    private Integer orderId;
    private Integer batchNumber;
    private String status;
    private String createdAt;
    private String confirmedAt;

    public Integer getId() { return id; }
    public Integer getOrderId() { return orderId; }
    public int getBatchNumber() { return batchNumber == null ? 1 : batchNumber; }
    public String getStatus() { return status == null ? "" : status; }
    public String getCreatedAt() { return createdAt == null ? "" : createdAt; }
    public String getConfirmedAt() { return confirmedAt == null ? "" : confirmedAt; }
}
