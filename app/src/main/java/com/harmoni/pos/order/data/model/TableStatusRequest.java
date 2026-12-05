package com.harmoni.pos.order.data.model;

public class TableStatusRequest {
    private final String status;
    private final Integer guestCount;
    private final String reason;

    public TableStatusRequest(String status, Integer guestCount, String reason) {
        this.status = status;
        this.guestCount = guestCount;
        this.reason = reason;
    }

    public String getStatus() { return status; }
    public Integer getGuestCount() { return guestCount; }
    public String getReason() { return reason; }
}
