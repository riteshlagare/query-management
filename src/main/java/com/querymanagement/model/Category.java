package com.querymanagement.model;

/** What a query is about, so admins can filter and route it. */
public enum Category {
    GENERAL("General"),
    TECHNICAL("Technical"),
    ACCOUNT("Account"),
    BILLING("Billing"),
    OTHER("Other");

    private final String label;

    Category(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
