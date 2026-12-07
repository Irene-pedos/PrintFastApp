package com.example.printfast.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class JobsResponse extends ApiResponse {
    @SerializedName("view")
    private String view;

    @SerializedName("jobs")
    private List<PrintRequest> jobs;

    public String getView() {
        return view;
    }

    public List<PrintRequest> getJobs() {
        return jobs;
    }
}
