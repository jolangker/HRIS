package hris.model;

public class AttendanceCorrection {
    private String id;
    private String attendanceId;
    private String nip;
    private String currentClockIn;
    private String currentClockOut;
    private String currentStatus;
    private String requestedClockIn;
    private String requestedClockOut;
    private String requestedStatus;
    private String reason;
    private String status;
    private String requestedAt;
    private String reviewedAt;
    private String reviewedBy;

    public AttendanceCorrection() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getAttendanceId() { return attendanceId; }
    public void setAttendanceId(String attendanceId) { this.attendanceId = attendanceId; }

    public String getNip() { return nip; }
    public void setNip(String nip) { this.nip = nip; }

    public String getCurrentClockIn() { return currentClockIn; }
    public void setCurrentClockIn(String currentClockIn) { this.currentClockIn = currentClockIn; }

    public String getCurrentClockOut() { return currentClockOut; }
    public void setCurrentClockOut(String currentClockOut) { this.currentClockOut = currentClockOut; }

    public String getCurrentStatus() { return currentStatus; }
    public void setCurrentStatus(String currentStatus) { this.currentStatus = currentStatus; }

    public String getRequestedClockIn() { return requestedClockIn; }
    public void setRequestedClockIn(String requestedClockIn) { this.requestedClockIn = requestedClockIn; }

    public String getRequestedClockOut() { return requestedClockOut; }
    public void setRequestedClockOut(String requestedClockOut) { this.requestedClockOut = requestedClockOut; }

    public String getRequestedStatus() { return requestedStatus; }
    public void setRequestedStatus(String requestedStatus) { this.requestedStatus = requestedStatus; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRequestedAt() { return requestedAt; }
    public void setRequestedAt(String requestedAt) { this.requestedAt = requestedAt; }

    public String getReviewedAt() { return reviewedAt; }
    public void setReviewedAt(String reviewedAt) { this.reviewedAt = reviewedAt; }

    public String getReviewedBy() { return reviewedBy; }
    public void setReviewedBy(String reviewedBy) { this.reviewedBy = reviewedBy; }

    @Override
    public String toString() {
        return nip + " - " + attendanceId + " (" + status + ")";
    }
}
