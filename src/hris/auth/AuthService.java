package hris.auth;

import hris.model.Staff;
import hris.store.StaffStore;
import java.security.SecureRandom;

public class AuthService {

    private static final String PASSWORD_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
    private static final int PASSWORD_LENGTH = 10;

    private final StaffStore store;

    public AuthService(StaffStore store) {
        this.store = store;
    }

    public Staff login(String email, String password) {
        if (email == null || email.trim().isEmpty() || password == null || password.trim().isEmpty()) {
            return null;
        }
        Staff staff = store.findByEmail(email.trim());
        if (staff != null && staff.getPasswordHash() != null
                && staff.getPasswordHash().equals(StaffStore.hashPassword(password))) {
            AuthSession.getInstance().login(staff);
            return staff;
        }
        return null;
    }

    public void logout() {
        AuthSession.getInstance().logout();
    }

    public static String generateRandomPassword() {
        SecureRandom random = new SecureRandom();
        StringBuilder sb = new StringBuilder(PASSWORD_LENGTH);
        for (int i = 0; i < PASSWORD_LENGTH; i++) {
            sb.append(PASSWORD_CHARS.charAt(random.nextInt(PASSWORD_CHARS.length())));
        }
        return sb.toString();
    }
}
