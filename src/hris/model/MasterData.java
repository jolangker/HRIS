package hris.model;

import hris.store.MasterDataStore;
import java.util.List;

public class MasterData {
    public static List<String> getPositions() {
        return MasterDataStore.getInstance().getItems("Positions");
    }

    public static List<String> getDepartments() {
        return MasterDataStore.getInstance().getItems("Departments");
    }

    public static List<String> getStatuses() {
        return MasterDataStore.getInstance().getItems("Statuses");
    }

    public static List<String> getGenders() {
        return MasterDataStore.getInstance().getItems("Genders");
    }

    public static List<String> getEmploymentTypes() {
        return MasterDataStore.getInstance().getItems("Employment Types");
    }

    public static List<String> getRoles() {
        return MasterDataStore.getInstance().getItems("Roles");
    }

    public static List<String> getAttendanceStatuses() {
        return MasterDataStore.getInstance().getItems("Attendance Statuses");
    }

    public static List<String> getCorrectionStatuses() {
        return MasterDataStore.getInstance().getItems("Correction Statuses");
    }

    public static List<String> getLeaveTypes() {
        return MasterDataStore.getInstance().getItems("Leave Types");
    }

    public static List<String> getLeaveStatuses() {
        return MasterDataStore.getInstance().getItems("Leave Statuses");
    }

    public static List<String> getOvertimeStatuses() {
        return MasterDataStore.getInstance().getItems("Overtime Statuses");
    }
}
