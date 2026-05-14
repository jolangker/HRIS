package hris;

import hris.store.MasterDataStore;
import java.util.List;

public class MasterDataStoreTest {
    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        testSeedData();
        testGetCategoryNames();
        testGetItems();
        testAddItem();
        testAddDuplicate();
        testUpdateItem();
        testUpdateItemDuplicate();
        testDeleteItem();
        testDeleteNonExistent();
        testAddItemNull();
        testUpdateItemNull();
        testDeleteItemNull();
        testAddItemWhitespace();
        testIsolatedStores();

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

    private static void testSeedData() {
        MasterDataStore store = MasterDataStore.getInstance();
        store.reset();
        check("positions seeded", store.getItems("Positions").size() == 8);
        check("departments seeded", store.getItems("Departments").size() == 6);
        check("statuses seeded", store.getItems("Statuses").size() == 2);
        check("genders seeded", store.getItems("Genders").size() == 2);
        check("employment types seeded", store.getItems("Employment Types").size() == 5);
    }

    private static void testGetCategoryNames() {
        List<String> names = MasterDataStore.getInstance().getCategoryNames();
        check("category names count", names.size() == 10);
        check("first category", "Positions".equals(names.get(0)));
        check("roles category present", names.contains("Roles"));
        check("leave types category present", names.contains("Leave Types"));
        check("leave statuses category present", names.contains("Leave Statuses"));
    }

    private static void testGetItems() {
        List<String> items = MasterDataStore.getInstance().getItems("Positions");
        check("getItems returns copy", items != MasterDataStore.getInstance().getItems("Positions"));
        check("getItems has Manager", items.contains("Manager"));
    }

    private static void testAddItem() {
        MasterDataStore store = MasterDataStore.getInstance();
        int before = store.getItems("Positions").size();
        store.addItem("Positions", "Test Position");
        check("add increases size", store.getItems("Positions").size() == before + 1);
        check("added item exists", store.getItems("Positions").contains("Test Position"));
        store.deleteItem("Positions", "Test Position");
    }

    private static void testAddDuplicate() {
        MasterDataStore store = MasterDataStore.getInstance();
        int before = store.getItems("Positions").size();
        store.addItem("Positions", "Manager");
        check("duplicate not added", store.getItems("Positions").size() == before);
        store.addItem("Positions", "manager");
        check("duplicate case-insensitive not added", store.getItems("Positions").size() == before);
    }

    private static void testUpdateItem() {
        MasterDataStore store = MasterDataStore.getInstance();
        store.addItem("Positions", "Temp Pos");
        store.updateItem("Positions", "Temp Pos", "Renamed Pos");
        check("update renamed item", store.getItems("Positions").contains("Renamed Pos"));
        check("old name gone", !store.getItems("Positions").contains("Temp Pos"));
        store.deleteItem("Positions", "Renamed Pos");
    }

    private static void testDeleteItem() {
        MasterDataStore store = MasterDataStore.getInstance();
        store.addItem("Positions", "Temp Pos");
        int before = store.getItems("Positions").size();
        store.deleteItem("Positions", "Temp Pos");
        check("delete reduces size", store.getItems("Positions").size() == before - 1);
        check("deleted item gone", !store.getItems("Positions").contains("Temp Pos"));
    }

    private static void testDeleteNonExistent() {
        MasterDataStore store = MasterDataStore.getInstance();
        int before = store.getItems("Positions").size();
        store.deleteItem("Positions", "Nonexistent Item");
        check("delete non-existent does nothing", store.getItems("Positions").size() == before);
    }

    private static void testUpdateItemDuplicate() {
        MasterDataStore store = MasterDataStore.getInstance();
        int before = store.getItems("Positions").size();
        store.updateItem("Positions", "Staff", "Manager");
        check("update to existing duplicate rejected", store.getItems("Positions").size() == before);
        check("original item unchanged", store.getItems("Positions").contains("Staff"));
        check("existing item still present", store.getItems("Positions").contains("Manager"));
    }

    private static void testAddItemNull() {
        MasterDataStore store = MasterDataStore.getInstance();
        int before = store.getItems("Positions").size();
        store.addItem("Positions", null);
        check("add null does nothing", store.getItems("Positions").size() == before);
    }

    private static void testUpdateItemNull() {
        MasterDataStore store = MasterDataStore.getInstance();
        int before = store.getItems("Positions").size();
        store.updateItem("Positions", null, "Something");
        check("update null oldValue does nothing", store.getItems("Positions").size() == before);
        store.updateItem("Positions", "Manager", null);
        check("update null newValue does nothing", store.getItems("Positions").size() == before);
    }

    private static void testDeleteItemNull() {
        MasterDataStore store = MasterDataStore.getInstance();
        int before = store.getItems("Positions").size();
        store.deleteItem("Positions", null);
        check("delete null does nothing", store.getItems("Positions").size() == before);
    }

    private static void testAddItemWhitespace() {
        MasterDataStore store = MasterDataStore.getInstance();
        int before = store.getItems("Positions").size();
        store.addItem("Positions", "   ");
        check("add whitespace-only rejected", store.getItems("Positions").size() == before);
    }

    private static void testIsolatedStores() {
        MasterDataStore store1 = MasterDataStore.getInstance();
        MasterDataStore store2 = MasterDataStore.getInstance();
        check("singleton returns same instance", store1 == store2);
    }
}
