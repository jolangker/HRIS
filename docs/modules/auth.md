# Module 6: Authentication & Authorization

## Objective
Provide secure user authentication, session management, and role-based access control to protect system data and ensure users can only access features appropriate to their role.

## Features

### 1.1 User Authentication

#### Login
- Users must authenticate with **Username** and **Password**
- System validates credentials against stored password hashes (BCrypt)
- Failed login attempts display generic error message (prevent user enumeration)
- Successful login creates a user session and redirects to the dashboard

#### Logout
- Users can logout from any screen via the sidebar or menu
- Logout terminates the active session immediately
- User is returned to the login screen

#### Session Timeout
- Automatic session timeout after period of inactivity (configurable, default 30 minutes)
- Background timer monitors user activity (mouse/keyboard events)
- Session expiry forces re-authentication

### 1.2 Password Security

#### Password Requirements
- Minimum 8 characters
- Must contain uppercase, lowercase, and number
- Special characters encouraged but optional

#### Password Hashing
- All passwords stored using **BCrypt** hashing algorithm
- Plain-text passwords never persisted
- Password comparison uses BCrypt verify method

#### Password Reset
- Admin can reset any staff password
- Reset generates temporary password or allows direct password change
- Staff can change their own password from profile/settings
- Password history prevents reuse of last 3 passwords (optional)

### 1.3 Session Management

#### SessionManager Singleton
- `SessionManager` class maintains the currently logged-in user
- Provides `getCurrentUser()`, `isAuthenticated()`, `getUserRole()` methods
- Cleared on logout or session timeout
- Thread-safe implementation for Swing event dispatch thread

#### Session Data
- User ID
- Username
- Full Name
- Role (Admin / Staff)
- Department
- Login timestamp
- Last activity timestamp

### 1.4 Role-Based Access Control (RBAC)

#### Roles
| Role | Description |
|------|-------------|
| **Admin** | Full system access, manage users, approve requests, configure system |
| **Staff** | Limited access, self-service features, submit requests, view own data |

#### Permission Matrix
| Feature | Admin | Staff |
|---------|-------|-------|
| View Staff Data | All | Self Only |
| Create Staff | Yes | No |
| Edit Staff | Yes | Limited Self Edit |
| Delete Staff | Yes | No |
| View Attendance | All | Self Only |
| Manage Attendance | Yes | No |
| Submit Leave | Yes | Yes |
| Approve Leave | Yes | No |
| Submit Overtime | Yes | Yes |
| Approve Overtime | Yes | No |
| View Reports | Yes | No |
| Manage Approval Rules | Yes | No |
| System Configuration | Yes | No |

#### UI Adaptation
- Sidebar/menu items filtered based on role permissions
- Unauthorized access attempts blocked at UI layer and backend layer
- Admin dashboard shows organization-wide widgets
- Staff dashboard shows personal widgets only

### 1.5 Account Management

#### Create Account
- Admin can create new user accounts
- Required fields: Username, Password, Full Name, Role
- Username must be unique across system
- Account linked to Employee record (via Employee ID)

#### Edit Account
- Admin can edit any account
- Staff can edit limited profile information
- Role changes logged in audit trail

#### Deactivate/Activate Account
- Admin can deactivate accounts without deleting data
- Deactivated accounts cannot login
- Reactivation restores full access

#### Delete Account
- Admin can permanently delete accounts
- Deletion requires confirmation dialog
- Associated employee data may be retained or anonymized based on policy

### 1.6 Audit & Logging

#### Login History
- System tracks every login attempt
- Logged data: User ID, Timestamp, Success/Failure, Machine Name
- Admin can view login history report

#### Failed Login Attempts
- Track consecutive failed attempts
- Optional account lockout after 5 failed attempts (configurable)
- Lockout duration: 15 minutes or until admin unlocks

#### Session Events
- Login
- Logout
- Session timeout
- Password change
- Role change

### 1.7 First-Time Setup

#### Default Admin Account
- System creates default Admin account on first run if no users exist
- Default credentials: `admin` / `admin123` (must be changed on first login)
- Prompts password change on initial login

### 1.8 Security Measures

#### Input Validation
- Username: alphanumeric, 3-20 characters
- Password: masked input field
- SQL injection prevention via parameterized queries

#### Screen Protection
- Login screen shown on startup
- Previous session cleared on application restart
- No "remember me" functionality (security best practice for desktop)

#### Audit Trail Integration
- All authentication events recorded in Audit Log
- Fields: user_id, module_name="Auth", action_type, timestamp, machine_name
