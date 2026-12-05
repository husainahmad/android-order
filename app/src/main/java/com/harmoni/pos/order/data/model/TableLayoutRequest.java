package com.harmoni.pos.order.data.model;

/**
 * One table's floor-plan layout update, sent to the menu service in a batch.
 * Positions and sizes are percentages of the floor-plan canvas.
 */
public class TableLayoutRequest {
    private final int id;
    private final Integer posX;
    private final Integer posY;
    private final Integer width;
    private final Integer height;

    public TableLayoutRequest(int id, Integer posX, Integer posY, Integer width, Integer height) {
        this.id = id;
        this.posX = posX;
        this.posY = posY;
        this.width = width;
        this.height = height;
    }

    public int getId() { return id; }
    public Integer getPosX() { return posX; }
    public Integer getPosY() { return posY; }
    public Integer getWidth() { return width; }
    public Integer getHeight() { return height; }
}
