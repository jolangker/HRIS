package hris.auth;

import hris.model.Staff;

public class AuthSession {

    private static AuthSession instance;
    private Staff currentUser;

    private AuthSession() {}

    public static AuthSession getInstance() {
        if (instance == null) {
            instance = new AuthSession();
        }
        return instance;
    }

    public void login(Staff user) {
        this.currentUser = user;
    }

    public void logout() {
        this.currentUser = null;
    }

    public Staff getCurrentUser() {
        return currentUser;
    }

    public boolean isLoggedIn() {
        return currentUser != null;
    }

    public boolean isAdmin() {
        return currentUser != null && "Admin".equals(currentUser.getRole());
    }

    public boolean isStaff() {
        return currentUser != null && "Staff".equals(currentUser.getRole());
    }
}
