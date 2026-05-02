package hris.model;

import java.util.Arrays;
import java.util.List;

public class MasterData {
    public static List<String> getPositions() {
        return Arrays.asList("Manager", "HR Officer", "Developer", "Accountant",
                "Marketing Lead", "Staff", "Senior Developer", "Director");
    }

    public static List<String> getDepartments() {
        return Arrays.asList("IT", "HR", "Finance", "Marketing", "Operations", "Sales");
    }

    public static List<String> getStatuses() {
        return Arrays.asList("Active", "Inactive");
    }

    public static List<String> getGenders() {
        return Arrays.asList("Male", "Female");
    }

    public static List<String> getEmploymentTypes() {
        return Arrays.asList("Full-Time", "Part-Time", "Probation", "Contract", "Intern");
    }
}