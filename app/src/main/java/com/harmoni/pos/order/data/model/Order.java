package com.harmoni.pos.order.data.model;

import java.io.Serializable;
import java.util.List;

public class Order implements Serializable {
    public static final int SERVICE_TYPE_TAKEAWAY_ID = 3;
    public static final String SERVICE_TYPE_TAKEAWAY_NAME = "Takeaway";
    public static final String SERVICE_TYPE_DINE_IN_NAME = "Dine In";

    private int id;
    private String orderNo;
    private String customerName;
    private String customerPhone;
    private String remark;
    private String status;
    private double subTotal;
    private double discountTotal;
    private double taxTotal;
    private double serviceChargeTotal;
    private double grandTotal;
    private String tableNumber;
    private String createdAt;
    private OrderPayment orderPayment;
    private List<OrderDetail> orderDetails;
    private List<OrderBatch> orderBatches;
    private int storeServiceTypesId;
    private Integer tableId;
    private String tableName;
    private int guestCount;

    public int getId() { return id; }
    public String getOrderNo() { return orderNo == null ? "" : orderNo; }
    public String getCustomerName() { return customerName == null ? "" : customerName; }
    public String getCustomerPhone() { return customerPhone == null ? "" : customerPhone; }
    public String getRemark() { return remark == null ? "" : remark; }
    public String getStatus() { return status == null ? "" : status; }
    public double getSubTotal() { return subTotal; }
    public double getDiscountTotal() { return discountTotal; }
    public double getTaxTotal() { return taxTotal; }
    public double getServiceChargeTotal() { return serviceChargeTotal; }
    public double getGrandTotal() { return grandTotal; }
    public String getTableNumber() { return tableNumber == null ? "" : tableNumber; }
    public String getCreatedAt() { return createdAt == null ? "" : createdAt; }
    public OrderPayment getOrderPayment() { return orderPayment; }
    public List<OrderDetail> getOrderDetails() { return orderDetails; }
    public List<OrderBatch> getOrderBatches() {
        return orderBatches == null ? new java.util.ArrayList<>() : orderBatches;
    }
    public int getStoreServiceTypesId() { return storeServiceTypesId; }
    public Integer getTableId() { return tableId; }
    public String getTableName() { return tableName == null ? "" : tableName; }
    public int getGuestCount() { return guestCount; }

    public String getServiceTypeName() {
        return storeServiceTypesId == SERVICE_TYPE_TAKEAWAY_ID
                ? SERVICE_TYPE_TAKEAWAY_NAME
                : SERVICE_TYPE_DINE_IN_NAME;
    }

    public boolean isConfirmed() { return OrderStatus.CONFIRMED.equalsIgnoreCase(getStatus()); }
    public boolean isPaid() { return OrderStatus.PAID.equalsIgnoreCase(getStatus()); }
    public boolean isVoid() { return OrderStatus.VOID.equalsIgnoreCase(getStatus()); }
    public boolean isOutstanding() { return !isPaid() && !isVoid(); }

    public String getPaymentName() {
        if (orderPayment == null) return PaymentMethods.PAYMENT_UNPAID;
        switch (orderPayment.getPaymentId()) {
            case PaymentMethods.METHOD_CASH: return PaymentMethods.PAYMENT_CASH;
            case PaymentMethods.METHOD_QR: return PaymentMethods.PAYMENT_QR;
            case PaymentMethods.METHOD_CARD: return PaymentMethods.PAYMENT_CARD;
            default: return PaymentMethods.PAYMENT_UNPAID;
        }
    }

    /** Whether any line in the order carries customization choices. */
    public boolean hasCustomizations() {
        if (orderDetails == null) return false;
        for (OrderDetail detail : orderDetails) {
            if (detail != null && detail.hasCustomizations()) return true;
        }
        return false;
    }

    /**
     * A one-line description of what was ordered, with each product's choices in
     * brackets, e.g. "Kopi (Sugar: Less, Milk: Oat) • Americano".
     */
    public String getItemsSummary() {
        if (orderDetails == null) return "";
        StringBuilder sb = new StringBuilder();
        for (OrderDetail detail : orderDetails) {
            if (detail == null) continue;
            String product = detail.getProductName().trim();
            if (product.isEmpty()) continue;
            String choices = detail.getGroupedCustomizationNames();
            String chunk = choices.isEmpty() ? product : product + " (" + choices + ")";
            if (sb.length() > 0) sb.append(" • ");
            sb.append(chunk);
        }
        return sb.toString();
    }
}
