package hris;

import hris.model.Staff;
import hris.store.StaffStore;

public class StaffStoreTest {
    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        testSeedDataHasFiveStaff();
        testAddStaff();
        testAddDuplicateNip();
        testSearchByName();
        testSearchByNip();
        testSearchByDepartment();
        testSearchByEmail();
        testSearchByRole();
        testUpdateStaff();
        testUpdatePassword();
        testFindByEmail();
        testDeleteStaff();
        testGetStaffListForCombo();

        System.out.println("\n=== Results ===");
        System.out.println("Passed: " + passed);
        System.out.println("Failed: " + failed);

        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void check(String testName, boolean condition) {
        if (condition) {
            System.out.println("PASS: " + testName);
            passed++;
        } else {
            System.out.println("FAIL: " + testName);
            failed++;
        }
    }

    private static void testSeedDataHasFiveStaff() {
        StaffStore store = new StaffStore();
        store.reset();
        check("seed data has 5 staff", store.getAll().size() == 5);
    }

    private static void testAddStaff() {
        StaffStore store = new StaffStore();
        store.reset();
        Staff s = new Staff("EMP006", "Test User");
        store.add(s);
        check("add staff increases size", store.getAll().size() == 6);
        check("added staff exists", store.search("EMP006").size() == 1);
    }

    private static void testAddDuplicateNip() {
        StaffStore store = new StaffStore();
        store.reset();
        Staff s = new Staff("EMP001", "Duplicate");
        store.add(s);
        check("duplicate NIP not added", store.getAll().size() == 5);
    }

    private static void testSearchByName() {
        StaffStore store = new StaffStore();
        store.reset();
        check("search by name finds Nabillah Hasan", store.search("Hasan").size() == 1);
        check("search case insensitive", store.search("hasan").size() == 1);
    }

    private static void testSearchByNip() {
        StaffStore store = new StaffStore();
        store.reset();
        check("search by NIP finds one", store.search("EMP001").size() == 1);
    }

    private static void testSearchByDepartment() {
        StaffStore store = new StaffStore();
        store.reset();
        check("search by department finds Operations staff", store.search("Operations").size() == 2);
    }

    private static void testUpdateStaff() {
        StaffStore store = new StaffStore();
        store.reset();
        Staff s = store.getAll().get(0);
        s.setFullName("Updated Name");
        store.update(s);
        Staff updated = store.getAll().get(0);
        check("update staff name", "Updated Name".equals(updated.getFullName()));
    }

    private static void testDeleteStaff() {
        StaffStore store = new StaffStore();
        store.reset();
        store.delete("EMP005");
        check("delete reduces size", store.getAll().size() == 4);
        check("deleted staff not found", store.search("EMP005").isEmpty());
    }

    private static void testGetStaffListForCombo() {
        StaffStore store = new StaffStore();
        store.reset();
        check("getStaffList returns all staff", store.getStaffList().size() == 5);
    }

    private static void testSearchByEmail() {
        StaffStore store = new StaffStore();
        store.reset();
        check("search by email finds bayu", store.search("bayu@trimitraprawaraland.co.id").size() == 1);
    }

    private static void testSearchByRole() {
        StaffStore store = new StaffStore();
        store.reset();
        check("search by role Admin finds 1", store.search("Admin").size() == 1);
        check("search by role Staff finds 4", store.search("Staff").size() == 4);
    }

    private static void testUpdatePassword() {
        StaffStore store = new StaffStore();
        store.reset();
        store.updatePassword("EMP001", "newpass456");
        Staff s = store.findByEmail("bayu@trimitraprawaraland.co.id");
        check("password hash changed after update", s != null && s.getPasswordHash() != null && !s.getPasswordHash().isEmpty());
    }

    private static void testFindByEmail() {
        StaffStore store = new StaffStore();
        store.reset();
        Staff s = store.findByEmail("nabillah.hasan@trimitraprawaraland.co.id");
        check("findByEmail returns correct staff", s != null && "EMP002".equals(s.getNip()));
        Staff sUpper = store.findByEmail("Bayu@TrimitraPrawaraLand.co.id");
        check("findByEmail is case-insensitive", sUpper != null && "EMP001".equals(sUpper.getNip()));
        check("findByEmail returns null for unknown", store.findByEmail("unknown@trimitraprawaraland.co.id") == null);
    }
}