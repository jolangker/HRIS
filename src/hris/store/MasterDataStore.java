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
        String trimmedNew = newValue.trim();
        for (String existing : items) {
            if (existing.equalsIgnoreCase(trimmedNew) && !existing.equalsIgnoreCase(oldValue.trim())) {
                return;
            }
        }
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).equalsIgnoreCase(oldValue.trim())) {
                items.set(i, trimmedNew);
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
        seedCategory("Positions", "Manager", "HR Officer", "Developer", "Accountant", "Marketing Lead", "Staff", "Senior Developer", "Director");
        seedCategory("Departments", "IT", "HR", "Finance", "Marketing", "Operations", "Sales");
        seedCategory("Statuses", "Active", "Inactive");
        seedCategory("Genders", "Male", "Female");
        seedCategory("Employment Types", "Full-Time", "Part-Time", "Probation", "Contract", "Intern");
    }

    private void seedCategory(String category, String... items) {
        List<String> list = new ArrayList<>();
        for (String item : items) {
            list.add(item);
        }
        data.put(category, list);
    }
}
