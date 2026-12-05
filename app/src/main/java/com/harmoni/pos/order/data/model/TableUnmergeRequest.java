package com.harmoni.pos.order.data.model;

/**
 * Request body for detaching a table from its merge master (or dissolving the
 * group when the master is given).
 */
public class TableUnmergeRequest {
    private final String tableNumber;

    public TableUnmergeRequest(String tableNumber) {
        this.tableNumber = tableNumber;
    }

    public String getTableNumber() { return tableNumber; }
}
