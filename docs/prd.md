# Product Requirements Document (PRD)
## DeskHR

---

# 1. Executive Summary

## Product Name
DeskHR

## Product Vision
Build an internal Human Resource Information System (HRIS) desktop application called DeskHR that centralizes employee management, attendance tracking, leave management, overtime requests, and approval workflows into a single secure operational platform.

The application aims to reduce manual HR administration, improve data accuracy, shorten approval cycles, and provide operational visibility for HR teams and management.

## Product Goals
- Centralize employee data
- Simplify attendance recording
- Digitize leave and overtime requests
- Provide simple approval workflow
- Reduce manual HR administration

## Success Metrics
- Attendance can be recorded digitally
- Leave requests can be submitted and approved
- Overtime requests can be submitted and approved
- Employee data stored centrally
- Reports can be generated successfully

---

# 2. Product Scope

## Included Modules
1. Data Staff
2. Attendance
3. Leave
4. Overtime
5. Approval Request
6. Authentication & Authorization

## Out of Scope (Phase 1)
- Payroll processing
- Mobile application
- Biometric integration
- Face recognition
- Multi-company support
- Advanced analytics

---

# 3. Target Users

## Admin
Responsibilities:
- Manage employee records
- Monitor attendance
- Approve leave and overtime requests
- Configure organizational data
- Generate reports
- Manage user accounts and permissions
- Maintain system configuration

## Staff
Responsibilities:
- View personal attendance
- Submit leave requests
- Submit overtime requests
- Track approval status
- Request attendance corrections
- Update limited personal information

---

# 4. User Roles & Permissions

| Feature | Admin | Staff |
|---|---|---|
| View Staff Data | Yes | Self Only |
| Create Staff | Yes | No |
| Edit Staff | Yes | Limited Self Edit |
| Delete Staff | Yes | No |
| View Attendance | Yes | Self Only |
| Manage Attendance | Yes | No |
| Submit Leave | Yes | Yes |
| Approve Leave | Yes | No |
| Submit Overtime | Yes | Yes |
| Approve Overtime | Yes | No |
| View Reports | Yes | No |
| Manage Approval Rules | Yes | No |

---

# 5. Functional Requirements

The detailed functional requirements for each module have been moved to separate documents:

- [Module 1: Data Staff](modules/data-staff.md)
- [Module 2: Attendance](modules/attendance.md)
- [Module 3: Leave](modules/leave.md)
- [Module 4: Overtime](modules/overtime.md)
- [Module 5: Approval Request](modules/approval-request.md)
- [Module 6: Authentication & Authorization](modules/auth.md)

---

# 6. Dashboard Requirements

## Admin Dashboard
Widgets:
- Total employees
- Present employees today
- Late employees today
- Pending approvals
- Employees on leave
- Overtime statistics
- Attendance summary
- Department statistics

## Staff Dashboard
Widgets:
- Attendance summary
- Leave balance
- Pending requests
- Approval history

---

# 7. Reporting Requirements

## Attendance Reports
- Daily attendance
- Monthly attendance summary
- Late attendance report
- Absence report

## Leave Reports
- Leave balance report
- Leave usage report
- Leave trend report

## Overtime Reports
- Employee overtime report
- Department overtime report
- Monthly overtime summary

## Staff Reports
- Employee list
- Department distribution
- Employment status report

## Export Formats
Supported export formats:
- PDF
- Excel
- CSV

---

# 8. Notifications

## Notification Channels
- In-app notifications
- Desktop notifications
- Email notifications (optional)

## Notification Events
- New approval request
- Approval status update
- Attendance anomalies
- Leave balance warning
- Upcoming leave reminder

---

# 9. Non-Functional Requirements

## Performance
- System should support at least 100 employees
- Attendance data should load properly

## Security
- Role-based access control
- Password hashing using BCrypt
- Session timeout
- Audit logging
- Data encryption

## Reliability
- Automatic backup
- Error logging
- Recovery mechanism

## Usability
- Responsive desktop layout
- Simple navigation
- Consistent UI components
- Accessible form validation

## Scalability
- Modular code structure for future development

---

# 10. Technical Requirements

## Suggested Architecture
- Java Desktop Application
- Monolithic desktop architecture
- Direct database connection
- Relational database

## Suggested Technology Stack

### Application Framework
- Java SE
- Java Swing
- Apache Ant

### Database
- MySQL

### Database Connectivity
- JDBC

### Reporting
- JasperReports for PDF and report generation
- Apache POI for Excel export

### Authentication
- Session-based authentication
- Role-based authorization
- SessionManager singleton class for logged-in user session handling
- Automatic session timeout using background timer

---

# 11. Data Model Overview

## Core Entities

### Employee
- employee_id (PK)
- employee_name
- department
- position
- reporting_manager_id
- username
- password_hash
- role

### Attendance
- attendance_id (PK)
- employee_id (FK)
- attendance_date
- clock_in_time
- clock_out_time
- attendance_status

### Leave Balance
- balance_id (PK)
- employee_id (FK)
- leave_type
- quota
- used
- remaining

### Leave Request
- leave_id (PK)
- employee_id (FK)
- leave_type
- start_date
- end_date
- reason
- approval_status

### Overtime Request
- overtime_id (PK)
- employee_id (FK)
- overtime_date
- start_time
- end_time
- reason
- approval_status

### Approval
- approval_id (PK)
- leave_id (FK, nullable)
- overtime_id (FK, nullable)
- attendance_correction_id (FK, nullable)
- approver_id (FK)
- approval_status

### Attendance Policy
- working_start_time
- working_end_time
- late_tolerance

### Leave Policy
- leave_quota
- leave_type

### Overtime Policy
- minimum_overtime
- maximum_overtime

### Audit Log
- audit_log_id (PK)
- user_id (FK)
- module_name
- action_type
- affected_record_id
- old_value
- new_value
- machine_name
- created_at

---

# 12. Workflow Examples

## Leave Request Workflow
1. Staff submits leave request
2. System validates leave balance
3. System checks Reporting Manager assignment
4. Reporting Manager receives notification if assigned
5. If no Reporting Manager exists, Admin receives notification
6. Request approved/rejected
7. Leave balance updated
8. Staff notified

## Overtime Workflow
1. Staff submits overtime request
2. System checks Reporting Manager assignment
3. Reporting Manager reviews request if assigned
4. If no Reporting Manager exists, Admin reviews request
5. Request finalized
6. Overtime record stored

---

# 13. Error Handling

The system should:
- Show user-friendly error messages
- Prevent duplicate submissions
- Validate mandatory fields
- Log system errors
- Maintain transaction integrity

---

# 14. Audit & Compliance

The system must track:
- User login history
- Data modification history
- Approval actions
- Attendance corrections
- Leave adjustments

Audit logs should contain:
- User ID
- Timestamp
- Action type
- Affected record
- Previous value
- New value

---

# 15. Future Enhancements

Potential future modules:
- Payroll integration
- Recruitment system
- Performance appraisal
- Training management
- Mobile application
- Biometric attendance integration
- Face recognition attendance
- Multi-company support
- AI attendance anomaly detection

---

# 16. Risks & Constraints

## Risks
- Inaccurate attendance data
- Approval bottlenecks
- User resistance to adoption
- Data migration issues
- Security vulnerabilities

## Mitigation
- Validation rules
- Approval SLA monitoring
- User training
- Backup procedures
- Security audits

---

# 17. Acceptance Criteria

## General Acceptance
- Users can authenticate successfully
- Role permissions enforced correctly
- Data saved without corruption
- Reports generated accurately
- Approval workflows function correctly

## Module Acceptance

### Data Staff
- CRUD operations work correctly
- Search/filter works properly
- Import/export functions correctly

### Attendance
- Check-in/check-out recorded accurately
- Attendance reports generated correctly

### Leave
- Leave balance updates correctly
- Approval workflow functions properly

### Overtime
- Overtime requests validated correctly
- Approval process updates status correctly

### Approval Request
- Requests routed to correct approvers
- Notifications triggered correctly
- Audit logs recorded correctly

---

# 18. Conclusion

DeskHR is a simple HRIS desktop application designed for small-scale organizational employee management. The system focuses on core HR operations such as employee data management, attendance tracking, leave requests, overtime requests, and approval workflows.

With a simplified MVP scope and Java Swing-based desktop architecture, DeskHR is suitable as a college software engineering project while still demonstrating practical business process implementation.
