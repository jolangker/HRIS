package hris.store;

import hris.model.Staff;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class StaffStore {
    private final List<Staff> staffList = new ArrayList<>();

    public StaffStore() {
        seedData();
    }

    public void add(Staff staff) {
        if (staff.getNip() == null || staff.getNip().trim().isEmpty()) {
            throw new IllegalArgumentException("NIP cannot be empty");
        }
        for (Staff s : staffList) {
            if (s.getNip().equalsIgnoreCase(staff.getNip())) {
                return;
            }
        }
        staffList.add(staff);
    }

    public void update(Staff updated) {
        for (int i = 0; i < staffList.size(); i++) {
            if (staffList.get(i).getNip().equalsIgnoreCase(updated.getNip())) {
                staffList.set(i, updated);
                return;
            }
        }
    }

    public void delete(String nip) {
        staffList.removeIf(s -> s.getNip().equalsIgnoreCase(nip));
    }

    public List<Staff> getAll() {
        return new ArrayList<>(staffList);
    }

    public List<Staff> search(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return getAll();
        }
        String kw = keyword.toLowerCase().trim();
        return staffList.stream()
                .filter(s ->
                        (s.getNip() != null && s.getNip().toLowerCase().contains(kw)) ||
                        (s.getFullName() != null && s.getFullName().toLowerCase().contains(kw)) ||
                        (s.getDepartment() != null && s.getDepartment().toLowerCase().contains(kw)) ||
                        (s.getPosition() != null && s.getPosition().toLowerCase().contains(kw)))
                .collect(Collectors.toList());
    }

    public List<Staff> getStaffList() {
        return new ArrayList<>(staffList);
    }

    private void seedData() {
        Staff s1 = new Staff("EMP001", "John Doe");
        s1.setPosition("Manager");
        s1.setDepartment("IT");
        s1.setEmail("john.doe@company.com");
        s1.setPhone("+62811111111");
        s1.setHireDate("2020-01-15");
        s1.setAddress("Jl. Sudirman No. 1, Jakarta");
        s1.setStatus("Active");
        s1.setGender("Male");
        s1.setBirthDate("1985-06-20");
        s1.setSalary("15000000");
        s1.setEmploymentType("Full-Time");
        staffList.add(s1);

        Staff s2 = new Staff("EMP002", "Jane Smith");
        s2.setPosition("HR Officer");
        s2.setDepartment("HR");
        s2.setEmail("jane.smith@company.com");
        s2.setPhone("+62812222222");
        s2.setHireDate("2021-03-10");
        s2.setAddress("Jl. Thamrin No. 5, Jakarta");
        s2.setStatus("Active");
        s2.setGender("Female");
        s2.setBirthDate("1990-11-05");
        s2.setSalary("12000000");
        s2.setEmploymentType("Full-Time");
        s2.setReportingManager("EMP001");
        staffList.add(s2);

        Staff s3 = new Staff("EMP003", "Bob Johnson");
        s3.setPosition("Developer");
        s3.setDepartment("IT");
        s3.setEmail("bob.johnson@company.com");
        s3.setPhone("+62813333333");
        s3.setHireDate("2022-06-01");
        s3.setAddress("Jl. Kuningan No. 10, Jakarta");
        s3.setStatus("Active");
        s3.setGender("Male");
        s3.setBirthDate("1995-02-14");
        s3.setSalary("10000000");
        s3.setEmploymentType("Probation");
        s3.setReportingManager("EMP001");
        staffList.add(s3);

        Staff s4 = new Staff("EMP004", "Alice Brown");
        s4.setPosition("Accountant");
        s4.setDepartment("Finance");
        s4.setEmail("alice.brown@company.com");
        s4.setPhone("+62814444444");
        s4.setHireDate("2023-01-20");
        s4.setAddress("Jl. Gatot Subroto No. 8, Jakarta");
        s4.setStatus("Active");
        s4.setGender("Female");
        s4.setBirthDate("1992-08-30");
        s4.setSalary("11000000");
        s4.setEmploymentType("Contract");
        s4.setReportingManager("EMP001");
        staffList.add(s4);

        Staff s5 = new Staff("EMP005", "Charlie Lee");
        s5.setPosition("Marketing Lead");
        s5.setDepartment("Marketing");
        s5.setEmail("charlie.lee@company.com");
        s5.setPhone("+62815555555");
        s5.setHireDate("2021-09-12");
        s5.setAddress("Jl. Casablanca No. 3, Jakarta");
        s5.setStatus("Active");
        s5.setGender("Male");
        s5.setBirthDate("1988-04-18");
        s5.setSalary("13000000");
        s5.setEmploymentType("Full-Time");
        staffList.add(s5);
    }
}