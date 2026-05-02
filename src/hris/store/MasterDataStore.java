package hris.store;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class MasterDataStore {
    private static MasterDataStore instance;
    private final Map<String, List<String>> data;

    private MasterDataStore() {
        data = new LinkedHashMap<>();
        seedData();
    }

    public static MasterDataStore getInstance() {
        if (instance == null) {
            instance = new MasterDataStore();
        }
        return instance;
    }

    public List<String> getCategoryNames() {
        return new ArrayList<>(data.keySet());
    }

    public List<String> getItems(String category) {
        List<String> items = data.get(category);
        return items != null ? new ArrayList<>(items) : new ArrayList<>();
    }

    public void addItem(String category, String value) {
        if (value == null || value.trim().isEmpty()) {
            return;
        }
        List<String> items = data.get(category);
        if (items == null) {
            return;
        }
        for (String existing : items) {
            if (existing.equalsIgnoreCase(value.trim())) {
                return;
            }
        }
        items.add(value.trim());
    }

    public void updateItem(String category, String oldValue, String newValue) {
        if (oldValue == null || newValue == null || newValue.trim().isEmpty()) {
            return;
        }
        List<String> items = data.get(category);
        if (items == null) {
            return;
        }
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).equalsIgnoreCase(oldValue.trim())) {
                items.set(i, newValue.trim());
                return;
            }
        }
    }

    public void deleteItem(String category, String value) {
        if (value == null) {
            return;
        }
        List<String> items = data.get(category);
        if (items == null) {
            return;
        }
        items.removeIf(item -> item.equalsIgnoreCase(value.trim()));
    }

    private void seedData() {
        List<String> positions = new ArrayList<>();
        positions.add("Manager");
        positions.add("HR Officer");
        positions.add("Developer");
        positions.add("Accountant");
        positions.add("Marketing Lead");
        positions.add("Staff");
        positions.add("Senior Developer");
        positions.add("Director");
        data.put("Positions", positions);

        List<String> departments = new ArrayList<>();
        departments.add("IT");
        departments.add("HR");
        departments.add("Finance");
        departments.add("Marketing");
        departments.add("Operations");
        departments.add("Sales");
        data.put("Departments", departments);

        List<String> statuses = new ArrayList<>();
        statuses.add("Active");
        statuses.add("Inactive");
        data.put("Statuses", statuses);

        List<String> genders = new ArrayList<>();
        genders.add("Male");
        genders.add("Female");
        data.put("Genders", genders);

        List<String> employmentTypes = new ArrayList<>();
        employmentTypes.add("Full-Time");
        employmentTypes.add("Part-Time");
        employmentTypes.add("Probation");
        employmentTypes.add("Contract");
        employmentTypes.add("Intern");
        data.put("Employment Types", employmentTypes);
    }
}
