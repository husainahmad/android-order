package com.harmoni.pos.order.data.model;

import java.io.Serializable;

public class DiningTable implements Serializable {
    public static final String STATUS_AVAILABLE = "AVAILABLE";
    public static final String STATUS_OCCUPIED = "OCCUPIED";
    public static final String STATUS_RESERVED = "RESERVED";
    public static final String STATUS_BILL_REQUESTED = "BILL_REQUESTED";

    private int id;
    private String name;
    private String zone;
    private Integer floorId;
    private String floorName;
    private DiningFloor floor;
    private int capacity;
    private String shape;
    private Integer posX;
    private Integer posY;
    private Integer width;
    private Integer height;
    private String status;
    private String openedAt;
    private int guestCount;
    private double runningTotal;
    private Integer activeOrderId;

    public int getId() { return id; }
    public String getName() { return name == null ? "" : name; }
    public String getZone() { return zone == null ? "" : zone; }
    public Integer getFloorId() { return floorId; }
    public String getFloorName() { return floorName == null ? "" : floorName; }
    public DiningFloor getFloor() { return floor; }
    public int getCapacity() { return capacity; }
    public String getShape() { return shape == null ? "SQUARE" : shape; }
    public Integer getPosX() { return posX; }
    public Integer getPosY() { return posY; }
    public Integer getWidth() { return width; }
    public Integer getHeight() { return height; }
    public String getStatus() { return status == null ? STATUS_AVAILABLE : status; }
    public String getOpenedAt() { return openedAt == null ? "" : openedAt; }
    public int getGuestCount() { return guestCount; }
    public double getRunningTotal() { return runningTotal; }
    public Integer getActiveOrderId() { return activeOrderId; }

    /**
     * Returns a copy of this table with the floor-plan layout replaced.
     * The original instance is left untouched so Compose observes a new state.
     */
    public DiningTable withLayout(Integer posX, Integer posY, Integer width, Integer height) {
        DiningTable copy = new DiningTable();
        copy.id = this.id;
        copy.name = this.name;
        copy.zone = this.zone;
        copy.floorId = this.floorId;
        copy.floorName = this.floorName;
        copy.floor = this.floor;
        copy.capacity = this.capacity;
        copy.shape = this.shape;
        copy.posX = posX;
        copy.posY = posY;
        copy.width = width;
        copy.height = height;
        copy.status = this.status;
        copy.openedAt = this.openedAt;
        copy.guestCount = this.guestCount;
        copy.runningTotal = this.runningTotal;
        copy.activeOrderId = this.activeOrderId;
        return copy;
    }

    public boolean isAvailable() {
        return STATUS_AVAILABLE.equalsIgnoreCase(getStatus());
    }

    public boolean isOccupied() {
        return STATUS_OCCUPIED.equalsIgnoreCase(getStatus())
                || STATUS_BILL_REQUESTED.equalsIgnoreCase(getStatus());
    }

    public boolean isBillRequested() {
        return STATUS_BILL_REQUESTED.equalsIgnoreCase(getStatus());
    }
}
