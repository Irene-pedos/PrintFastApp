package com.example.printfast.model;

import com.google.gson.annotations.SerializedName;

import java.io.Serializable;

public class PrintRequest implements Serializable {
    @SerializedName("request_id")
    private int requestId;

    @SerializedName("requester_id")
    private int requesterId;

    @SerializedName("requester_name")
    private String requesterName;

    @SerializedName("document_title")
    private String documentTitle;

    @SerializedName("page_count")
    private int pageCount;

    @SerializedName("copies")
    private int copies;

    @SerializedName("print_mode")
    private String printMode;

    @SerializedName("file_path")
    private String filePath;

    @SerializedName("status")
    private String status;

    @SerializedName("display_status")
    private String displayStatus;

    @SerializedName("created_at")
    private String createdAt;

    @SerializedName("deleted_at")
    private String deletedAt;

    public int getRequestId() {
        return requestId;
    }

    public int getRequesterId() {
        return requesterId;
    }

    public String getRequesterName() {
        return requesterName;
    }

    public String getDocumentTitle() {
        return documentTitle;
    }

    public int getPageCount() {
        return pageCount;
    }

    public int getCopies() {
        return copies;
    }

    public String getPrintMode() {
        return printMode;
    }

    public String getFilePath() {
        return filePath;
    }

    public String getStatus() {
        return status;
    }

    public String getDisplayStatus() {
        return displayStatus != null ? displayStatus : status;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public String getDeletedAt() {
        return deletedAt;
    }

    public boolean isCancelled() {
        return deletedAt != null || "cancelled".equalsIgnoreCase(displayStatus);
    }
}
