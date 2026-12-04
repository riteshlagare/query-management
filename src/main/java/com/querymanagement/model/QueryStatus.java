package com.querymanagement.model;

/** The lifecycle of a query: it starts OPEN and an admin moves it forward. */
public enum QueryStatus {
    OPEN("Open"),
    IN_PROGRESS("In progress"),
    RESOLVED("Resolved"),
    CLOSED("Closed");

    private final String label;

    QueryStatus(String label) {
        this.label = label;
    }

    /** Human-friendly text shown on the pages. */
    public String getLabel() {
        return label;
    }
}
