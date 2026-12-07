package com.example.printfast.model;

import com.google.gson.annotations.SerializedName;

public class JobResponse extends ApiResponse {
    @SerializedName("job")
    private PrintRequest job;

    public PrintRequest getJob() {
        return job;
    }
}
