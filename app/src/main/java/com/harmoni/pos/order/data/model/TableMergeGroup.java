package com.harmoni.pos.order.data.model;

import com.google.gson.annotations.SerializedName;

import java.util.Collections;
import java.util.List;

/**
 * A linked table merge group: one master table plus its child tables.
 */
public class TableMergeGroup {
    @SerializedName("masterTableNumber")
    private String masterTableNumber;

    @SerializedName("memberTableNumbers")
    private List<String> memberTableNumbers;

    public String getMasterTableNumber() {
        return masterTableNumber == null ? "" : masterTableNumber;
    }

    public List<String> getMemberTableNumbers() {
        return memberTableNumbers == null ? Collections.emptyList() : memberTableNumbers;
    }
}
