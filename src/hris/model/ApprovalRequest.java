package hris.model;

public class ApprovalRequest {
    private long id;
    private String requestType;
    private long referenceId;
    private String requesterNip;
    private String requesterName;
    private String assignedApproverNip;
    private String assignedApproverName;
    private String status;
    private String requestedAt;
    private String reviewedAt;
    private String reviewedBy;
    private String reviewedByName;
    private String reviewerNotes;
    private String summary;
    private String reason;

    public ApprovalRequest() {}

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getRequestType() { return requestType; }
    public void setRequestType(String requestType) { this.requestType = requestType; }

    public long getReferenceId() { return referenceId; }
    public void setReferenceId(long referenceId) { this.referenceId = referenceId; }

    public String getRequesterNip() { return requesterNip; }
    public void setRequesterNip(String requesterNip) { this.requesterNip = requesterNip; }

    public String getRequesterName() { return requesterName; }
    public void setRequesterName(String requesterName) { this.requesterName = requesterName; }

    public String getAssignedApproverNip() { return assignedApproverNip; }
    public void setAssignedApproverNip(String assignedApproverNip) { this.assignedApproverNip = assignedApproverNip; }

    public String getAssignedApproverName() { return assignedApproverName; }
    public void setAssignedApproverName(String assignedApproverName) { this.assignedApproverName = assignedApproverName; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRequestedAt() { return requestedAt; }
    public void setRequestedAt(String requestedAt) { this.requestedAt = requestedAt; }

    public String getReviewedAt() { return reviewedAt; }
    public void setReviewedAt(String reviewedAt) { this.reviewedAt = reviewedAt; }

    public String getReviewedBy() { return reviewedBy; }
    public void setReviewedBy(String reviewedBy) { this.reviewedBy = reviewedBy; }

    public String getReviewedByName() { return reviewedByName; }
    public void setReviewedByName(String reviewedByName) { this.reviewedByName = reviewedByName; }

    public String getReviewerNotes() { return reviewerNotes; }
    public void setReviewerNotes(String reviewerNotes) { this.reviewerNotes = reviewerNotes; }

    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    @Override
    public String toString() {
        return requestType + " #" + referenceId + " - " + status;
    }
}
