package hris.model;

public class LeaveBalance {
    private long id;
    private String nip;
    private String fullName;
    private String leaveType;
    private int year;
    private double entitlementDays;
    private double usedDays;
    private double pendingDays;

    public LeaveBalance() {}

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getNip() { return nip; }
    public void setNip(String nip) { this.nip = nip; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getLeaveType() { return leaveType; }
    public void setLeaveType(String leaveType) { this.leaveType = leaveType; }

    public int getYear() { return year; }
    public void setYear(int year) { this.year = year; }

    public double getEntitlementDays() { return entitlementDays; }
    public void setEntitlementDays(double entitlementDays) { this.entitlementDays = entitlementDays; }

    public double getUsedDays() { return usedDays; }
    public void setUsedDays(double usedDays) { this.usedDays = usedDays; }

    public double getPendingDays() { return pendingDays; }
    public void setPendingDays(double pendingDays) { this.pendingDays = pendingDays; }

    public double getRemainingDays() {
        return entitlementDays - usedDays - pendingDays;
    }

    @Override
    public String toString() {
        return nip + " - " + leaveType + " " + year + ": " + getRemainingDays() + " remaining";
    }
}
