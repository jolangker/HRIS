package hris.model;

public class Attendance {
    private String id;
    private String nip;
    private String attendanceDate;
    private String clockIn;
    private String clockOut;
    private String status;
    private String workHours;
    private String notes;
    private String staffFullName;

    public Attendance() {}

    public Attendance(String nip, String attendanceDate) {
        this.nip = nip;
        this.attendanceDate = attendanceDate;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getNip() { return nip; }
    public void setNip(String nip) { this.nip = nip; }

    public String getAttendanceDate() { return attendanceDate; }
    public void setAttendanceDate(String attendanceDate) { this.attendanceDate = attendanceDate; }

    public String getClockIn() { return clockIn; }
    public void setClockIn(String clockIn) { this.clockIn = clockIn; }

    public String getClockOut() { return clockOut; }
    public void setClockOut(String clockOut) { this.clockOut = clockOut; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getWorkHours() { return workHours; }
    public void setWorkHours(String workHours) { this.workHours = workHours; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public String getStaffFullName() { return staffFullName; }
    public void setStaffFullName(String staffFullName) { this.staffFullName = staffFullName; }

    @Override
    public String toString() {
        return attendanceDate + " - " + nip + " (" + status + ")";
    }
}
