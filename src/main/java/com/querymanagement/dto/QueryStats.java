package com.querymanagement.dto;

/** How many queries are in each status. Used by the dashboards. */
public class QueryStats {

    private final long open;
    private final long inProgress;
    private final long resolved;
    private final long closed;

    public QueryStats(long open, long inProgress, long resolved, long closed) {
        this.open = open;
        this.inProgress = inProgress;
        this.resolved = resolved;
        this.closed = closed;
    }

    public long getOpen() {
        return open;
    }

    public long getInProgress() {
        return inProgress;
    }

    public long getResolved() {
        return resolved;
    }

    public long getClosed() {
        return closed;
    }

    public long getTotal() {
        return open + inProgress + resolved + closed;
    }
}
