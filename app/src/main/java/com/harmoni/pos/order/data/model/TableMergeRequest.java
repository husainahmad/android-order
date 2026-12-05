package com.harmoni.pos.order.data.model;

/**
 * Request body for merging one table's open bill into a master table.
 */
public class TableMergeRequest {
    private final String sourceTableNumber;
    private final String targetTableNumber;

    public TableMergeRequest(String sourceTableNumber, String targetTableNumber) {
        this.sourceTableNumber = sourceTableNumber;
        this.targetTableNumber = targetTableNumber;
    }

    public String getSourceTableNumber() { return sourceTableNumber; }
    public String getTargetTableNumber() { return targetTableNumber; }
}
