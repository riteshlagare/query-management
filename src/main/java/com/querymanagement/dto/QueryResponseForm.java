package com.querymanagement.dto;

import com.querymanagement.model.QueryStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** The form an admin uses to answer a query and change its status. */
public class QueryResponseForm {

    @NotNull(message = "Please choose a status")
    private QueryStatus status;

    @Size(max = 2000, message = "Response must be at most 2000 characters")
    private String adminResponse;

    public QueryResponseForm() {
    }

    public QueryStatus getStatus() {
        return status;
    }

    public void setStatus(QueryStatus status) {
        this.status = status;
    }

    public String getAdminResponse() {
        return adminResponse;
    }

    public void setAdminResponse(String adminResponse) {
        this.adminResponse = adminResponse;
    }
}
