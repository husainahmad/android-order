package com.harmoni.pos.order.data.model;

import java.io.Serializable;

public class DiningFloor implements Serializable {
    private int id;
    private String name;

    public DiningFloor() {}

    public int getId() { return id; }
    public String getName() { return name == null ? "" : name; }
}
