package hris.ui;

import hris.model.MasterData;
import hris.model.Staff;
import hris.model.report.ReportResult;
import hris.store.JasperExportService;
import hris.store.ReportsStore;
import hris.store.StaffStore;
import hris.ui.components.*;
import java.awt.*;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.view.JasperViewer;

/**
 * Swiss Daylight Reports workspace with structured filter card, live preview table,
 * CSV export, and JasperReports PDF preview.
 */
public class ReportsPanel extends JPanel {

    private static final Logger logger = Logger.getLogger(ReportsPanel.class.getName());

    private final ReportsStore reportsStore;
    private final StaffStore staffStore;
    private ReportResult currentResult;

    private static final String[] REPORT_TYPES = {
            "Daily Attendance", "Monthly Attendance", "Late Attendance",
            "Leave Balance", "Leave Usage",
            "Overtime Employee", "Overtime Department",
            "Employee List", "Department Distribution"
    };

    private static final String[] MONTHS = {
            "01 - January", "02 - February", "03 - March", "04 - April",
            "05 - May", "06 - June", "07 - July", "08 - August",
            "09 - September", "10 - October", "11 - November", "12 - December"
    };

    private JComboBox<String> cmbReportType;
    private DatePickerField dateStart;
    private DatePickerField dateEnd;
    private JComboBox<String> cmbYear;
    private JComboBox<String> cmbMonth;
    private JComboBox<String> cmbDepartment;
    private JComboBox<String> cmbEmployee;
    private JComboBox<String> cmbStatusFilter;
    private JComboBox<String> cmbLeaveType;

    private JPanel dateGroup;
    private JPanel periodGroup;
    private JPanel empGroup;
    private JPanel statusGroup;
    private JPanel leaveTypeGroup;

    private JButton btnGenerate;
    private JButton btnExportCSV;
    private JButton btnExportPDF;

    private JTable tblPreview;
    private JPanel tableHost;
    private JLabel lblStatus;

    public ReportsPanel(ReportsStore reportsStore, StaffStore staffStore) {
        this.reportsStore = reportsStore;
        this.staffStore = staffStore;
        buildUi();
        populateCombos();
        updateFilterVisibility();
    }

    private void buildUi() {
        setLayout(new BorderLayout(0, 16));
        setBackground(AppTheme.CANVAS);
        setBorder(new EmptyBorder(20, 24, 24, 24));

        // Filter Card
        CardPanel filterCard = new CardPanel();
        filterCard.setLayout(new BoxLayout(filterCard, BoxLayout.Y_AXIS));
        filterCard.withPadding(16, 20, 16, 20);

        // Top row: Report Type + Actions
        JPanel topRow = new JPanel(new BorderLayout(12, 0));
        topRow.setOpaque(false);
        topRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel typeCluster = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        typeCluster.setOpaque(false);
        JLabel typeLbl = new JLabel("Report Type");
        typeLbl.setFont(AppTheme.FONT_SMALL_BOLD);
        typeLbl.setForeground(AppTheme.TEXT_SECONDARY);
        cmbReportType = new JComboBox<>(REPORT_TYPES);
        AppStyles.styleComboBox(cmbReportType);
        cmbReportType.setPreferredSize(new Dimension(220, 34));
        cmbReportType.addActionListener(e -> updateFilterVisibility());
        typeCluster.add(typeLbl);
        typeCluster.add(cmbReportType);
        topRow.add(typeCluster, BorderLayout.WEST);

        JPanel actionCluster = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actionCluster.setOpaque(false);
        btnExportCSV = UiButtons.secondary("Export CSV", Icons.get("download", 14, AppTheme.TEXT_SECONDARY));
        btnExportCSV.setEnabled(false);
        btnExportCSV.addActionListener(e -> exportCSV());

        btnExportPDF = UiButtons.secondary("Preview PDF", Icons.get("file-text", 14, AppTheme.TEXT_SECONDARY));
        btnExportPDF.setEnabled(false);
        btnExportPDF.addActionListener(e -> exportPDF());

        btnGenerate = UiButtons.primary("Generate Report", Icons.get("reports", 14, Color.WHITE));
        btnGenerate.addActionListener(e -> generateAndDisplay());

        actionCluster.add(btnExportCSV);
        actionCluster.add(btnExportPDF);
        actionCluster.add(btnGenerate);
        topRow.add(actionCluster, BorderLayout.EAST);

        filterCard.add(topRow);
        filterCard.add(Box.createVerticalStrut(12));

        JSeparator sep = new JSeparator();
        sep.setForeground(AppTheme.ROW_DIVIDER);
        sep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        filterCard.add(sep);
        filterCard.add(Box.createVerticalStrut(12));

        // Dynamic filter controls row
        JPanel filtersWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 6));
        filtersWrap.setOpaque(false);
        filtersWrap.setAlignmentX(Component.LEFT_ALIGNMENT);

        dateStart = new DatePickerField();
        dateStart.setPreferredSize(new Dimension(142, 34));
        dateEnd = new DatePickerField();
        dateEnd.setPreferredSize(new Dimension(142, 34));
        dateGroup = buildFilterPair("Date Range", dateStart, dateEnd);

        cmbYear = new JComboBox<>();
        AppStyles.styleComboBox(cmbYear);
        cmbYear.setPreferredSize(new Dimension(92, 34));
        cmbMonth = new JComboBox<>(MONTHS);
        AppStyles.styleComboBox(cmbMonth);
        cmbMonth.setPreferredSize(new Dimension(145, 34));
        periodGroup = buildFilterPair("Period", cmbYear, cmbMonth);

        cmbDepartment = new JComboBox<>();
        AppStyles.styleComboBox(cmbDepartment);
        cmbDepartment.setPreferredSize(new Dimension(150, 34));
        JPanel deptGroup = buildFilterSingle("Department", cmbDepartment);

        cmbEmployee = new JComboBox<>();
        AppStyles.styleComboBox(cmbEmployee);
        cmbEmployee.setPreferredSize(new Dimension(190, 34));
        empGroup = buildFilterSingle("Employee", cmbEmployee);

        cmbStatusFilter = new JComboBox<>();
        AppStyles.styleComboBox(cmbStatusFilter);
        cmbStatusFilter.setPreferredSize(new Dimension(130, 34));
        statusGroup = buildFilterSingle("Status", cmbStatusFilter);

        cmbLeaveType = new JComboBox<>();
        AppStyles.styleComboBox(cmbLeaveType);
        cmbLeaveType.setPreferredSize(new Dimension(130, 34));
        leaveTypeGroup = buildFilterSingle("Leave Type", cmbLeaveType);

        filtersWrap.add(dateGroup);
        filtersWrap.add(periodGroup);
        filtersWrap.add(deptGroup);
        filtersWrap.add(empGroup);
        filtersWrap.add(statusGroup);
        filtersWrap.add(leaveTypeGroup);
        filterCard.add(filtersWrap);

        add(filterCard, BorderLayout.NORTH);

        // Preview Table Card
        CardPanel previewCard = new CardPanel(new BorderLayout());
        tableHost = new JPanel(new BorderLayout());
        tableHost.setBackground(AppTheme.SURFACE);

        tblPreview = new JTable();
        ModernTable.apply(tblPreview);
        tblPreview.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);

        showEmptyPreview("No report generated yet",
                "Select your report type and filters above, then click Generate Report.");

        previewCard.add(tableHost, BorderLayout.CENTER);

        lblStatus = new JLabel("Ready");
        lblStatus.setFont(AppTheme.FONT_SMALL);
        lblStatus.setForeground(AppTheme.TEXT_SECONDARY);
        lblStatus.setOpaque(true);
        lblStatus.setBackground(AppTheme.SURFACE_SUBTLE);
        lblStatus.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, AppTheme.BORDER),
                new EmptyBorder(8, 16, 8, 16)));
        previewCard.add(lblStatus, BorderLayout.SOUTH);

        add(previewCard, BorderLayout.CENTER);
    }

    private JPanel buildFilterSingle(String label, JComponent field) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        JLabel l = new JLabel(label);
        l.setFont(AppTheme.FONT_CAPTION);
        l.setForeground(AppTheme.TEXT_MUTED);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(l);
        p.add(Box.createVerticalStrut(4));
        p.add(field);
        return p;
    }

    private JPanel buildFilterPair(String label, JComponent left, JComponent right) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        JLabel l = new JLabel(label);
        l.setFont(AppTheme.FONT_CAPTION);
        l.setForeground(AppTheme.TEXT_MUTED);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setBorder(new EmptyBorder(0, -6, 0, 0));
        row.add(left);
        row.add(right);

        p.add(l);
        p.add(Box.createVerticalStrut(4));
        p.add(row);
        return p;
    }

    private void showEmptyPreview(String title, String sub) {
        tableHost.removeAll();
        tableHost.add(ModernTable.createEmptyState("reports", title, sub), BorderLayout.CENTER);
        tableHost.revalidate();
        tableHost.repaint();
    }

    private void populateCombos() {
        cmbDepartment.addItem("All");
        try {
            for (String dept : MasterData.getDepartments()) cmbDepartment.addItem(dept);
        } catch (Exception ignored) {}

        cmbEmployee.addItem("All");
        try {
            for (Staff s : staffStore.getAll()) cmbEmployee.addItem(s.getNip() + " - " + s.getFullName());
        } catch (Exception ignored) {}

        cmbLeaveType.addItem("All");
        try {
            for (String lt : MasterData.getLeaveTypes()) cmbLeaveType.addItem(lt);
        } catch (Exception ignored) {}

        int currentYear = LocalDate.now().getYear();
        for (int y = currentYear - 5; y <= currentYear + 5; y++) cmbYear.addItem(String.valueOf(y));
        cmbYear.setSelectedItem(String.valueOf(currentYear));
        cmbMonth.setSelectedIndex(LocalDate.now().getMonthValue() - 1);

        dateStart.setLocalDate(LocalDate.now().withDayOfMonth(1));
        dateEnd.setLocalDate(LocalDate.now());
    }

    private void updateFilterVisibility() {
        int idx = cmbReportType.getSelectedIndex();
        dateGroup.setVisible(idx == 0 || idx == 2 || idx == 4 || idx == 5 || idx == 6);
        periodGroup.setVisible(idx == 1 || idx == 3);
        empGroup.setVisible(idx != 6 && idx != 8);
        boolean statVisible = idx == 0 || idx == 4 || idx == 5 || idx == 7 || idx == 8;
        statusGroup.setVisible(statVisible);
        leaveTypeGroup.setVisible(idx == 3 || idx == 4);

        if (statVisible) populateStatusCombo(idx);
        revalidate();
        repaint();
    }

    private void populateStatusCombo(int reportIdx) {
        String current = cmbStatusFilter.getSelectedItem() != null ? cmbStatusFilter.getSelectedItem().toString() : "All";
        cmbStatusFilter.removeAllItems();
        cmbStatusFilter.addItem("All");
        try {
            List<String> items;
            switch (reportIdx) {
                case 0: items = MasterData.getAttendanceStatuses(); break;
                case 4: case 5: items = MasterData.getOvertimeStatuses(); break;
                case 7: case 8: items = MasterData.getStatuses(); break;
                default: items = List.of();
            }
            for (String item : items) cmbStatusFilter.addItem(item);
        } catch (Exception ignored) {}
        cmbStatusFilter.setSelectedItem(current);
    }

    private void generateAndDisplay() {
        btnGenerate.setEnabled(false);
        lblStatus.setText("Generating report...");

        AsyncRunner.run(this::generateReport, result -> {
            btnGenerate.setEnabled(true);
            if (result == null || result.isEmpty()) {
                currentResult = null;
                btnExportCSV.setEnabled(false);
                btnExportPDF.setEnabled(false);
                lblStatus.setText("No records matched the selected filters.");
                showEmptyPreview("No matching records", "Adjust the date range or filters and generate again.");
                return;
            }
            displayResult(result);
        }, ex -> {
            btnGenerate.setEnabled(true);
            logger.log(Level.SEVERE, "Report generation failed", ex);
            lblStatus.setText("Failed to generate report.");
            ToastNotification.error(this, "Report error: " + ex.getMessage());
        });
    }

    private ReportResult generateReport() {
        int idx = cmbReportType.getSelectedIndex();
        String dept = getSelectedValue(cmbDepartment);
        String nip = getSelectedNip();
        switch (idx) {
            case 0: return reportsStore.getDailyAttendanceReport(getDateStart(), getDateEnd(), dept, nip, getSelectedValue(cmbStatusFilter));
            case 1: return reportsStore.getMonthlyAttendanceReport(getSelectedYear(), getSelectedMonth(), dept, nip);
            case 2: return reportsStore.getLateAttendanceReport(getDateStart(), getDateEnd(), dept, nip);
            case 3: return reportsStore.getLeaveBalanceReport(getSelectedYear(), dept, nip, getSelectedValue(cmbLeaveType));
            case 4: return reportsStore.getLeaveUsageReport(getDateStart(), getDateEnd(), dept, nip, getSelectedValue(cmbStatusFilter), getSelectedValue(cmbLeaveType));
            case 5: return reportsStore.getOvertimeEmployeeReport(getDateStart(), getDateEnd(), dept, nip, getSelectedValue(cmbStatusFilter));
            case 6: return reportsStore.getOvertimeDepartmentReport(getDateStart(), getDateEnd(), dept);
            case 7: return reportsStore.getEmployeeListReport(dept, nip, getSelectedValue(cmbStatusFilter), null);
            case 8: return reportsStore.getDepartmentDistributionReport(dept, getSelectedValue(cmbStatusFilter));
            default: return null;
        }
    }

    private void displayResult(ReportResult result) {
        currentResult = result;
        DefaultTableModel model = new DefaultTableModel(result.getHeaders(), 0) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };
        for (Object[] row : result.getRows()) model.addRow(row);

        tblPreview.setModel(model);
        ModernTable.apply(tblPreview);
        for (int col = 0; col < tblPreview.getColumnCount(); col++) {
            String h = tblPreview.getColumnName(col).toLowerCase();
            if ("status".equals(h)) ModernTable.setStatusColumn(tblPreview, col);
            else if (h.contains("nip") || h.contains("date") || h.contains("clock") || h.contains("hours")) {
                ModernTable.setMonoColumn(tblPreview, col);
            }
        }
        autoResizeColumns();

        tableHost.removeAll();
        tableHost.add(ModernTable.wrapInScrollPane(tblPreview), BorderLayout.CENTER);
        tableHost.revalidate();
        tableHost.repaint();

        btnExportCSV.setEnabled(true);
        btnExportPDF.setEnabled(true);
        lblStatus.setText(result.getRows().size() + " row(s) found  \u00B7  " + cmbReportType.getSelectedItem());
    }

    private void autoResizeColumns() {
        for (int col = 0; col < tblPreview.getColumnCount(); col++) {
            int max = 80;
            TableColumn tc = tblPreview.getColumnModel().getColumn(col);
            TableCellRenderer hr = tc.getHeaderRenderer();
            if (hr == null) hr = tblPreview.getTableHeader().getDefaultRenderer();
            Component hc = hr.getTableCellRendererComponent(tblPreview, tc.getHeaderValue(), false, false, 0, col);
            max = Math.max(max, hc.getPreferredSize().width);

            for (int row = 0; row < Math.min(tblPreview.getRowCount(), 100); row++) {
                TableCellRenderer r = tblPreview.getCellRenderer(row, col);
                Component c = r.getTableCellRendererComponent(tblPreview, tblPreview.getValueAt(row, col), false, false, row, col);
                max = Math.max(max, c.getPreferredSize().width);
            }
            tc.setPreferredWidth(Math.min(max + 24, 420));
            tc.setMinWidth(70);
        }
    }

    private void exportCSV() {
        if (currentResult == null || currentResult.isEmpty()) return;
        String suggested = cmbReportType.getSelectedItem().toString().replace(" ", "_") + "_" + LocalDate.now() + ".csv";
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File(suggested));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;

        File file = chooser.getSelectedFile();
        try (OutputStreamWriter writer = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)) {
            writer.write('\ufeff');
            writer.write("Report: " + cmbReportType.getSelectedItem() + "\n");
            writer.write("Filters: " + buildFilterDescription() + "\n");
            writer.write("Generated: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) + "\n\n");
            String[] headers = currentResult.getHeaders();
            for (int i = 0; i < headers.length; i++) {
                if (i > 0) writer.write(",");
                writer.write(escapeCsv(headers[i]));
            }
            writer.write("\n");
            for (Object[] row : currentResult.getRows()) {
                for (int i = 0; i < row.length; i++) {
                    if (i > 0) writer.write(",");
                    writer.write(escapeCsv(row[i] != null ? row[i].toString() : ""));
                }
                writer.write("\n");
            }
            ToastNotification.success(this, "CSV exported to " + file.getName());
        } catch (IOException e) {
            ToastNotification.error(this, "CSV export failed: " + e.getMessage());
        }
    }

    private void exportPDF() {
        if (currentResult == null || currentResult.isEmpty()) return;
        lblStatus.setText("Preparing JasperReports PDF preview...");
        btnExportPDF.setEnabled(false);

        AsyncRunner.run(() -> {
            JasperExportService exportService = new JasperExportService();
            String title = cmbReportType.getSelectedItem().toString();
            return exportService.getJasperPrint(currentResult, title, null);
        }, jasperPrint -> {
            btnExportPDF.setEnabled(true);
            lblStatus.setText(currentResult.getRows().size() + " row(s) found  \u00B7  Preview opened");
            JasperViewer viewer = new JasperViewer(jasperPrint, false);
            viewer.setTitle("PT. Trimitra Prawara Goldland, Tbk — Report Preview: " + cmbReportType.getSelectedItem());
            viewer.setLocationRelativeTo(this);
            viewer.setVisible(true);
        }, ex -> {
            btnExportPDF.setEnabled(true);
            logger.log(Level.SEVERE, "Failed to preview PDF", ex);
            lblStatus.setText("PDF preview failed.");
            ToastNotification.error(this, "PDF preview error: " + ex.getMessage());
        });
    }

    private String buildFilterDescription() {
        List<String> parts = new ArrayList<>();
        if (dateGroup.isVisible()) parts.add("Period " + getDateStart() + " to " + getDateEnd());
        if (periodGroup.isVisible()) parts.add("Period " + cmbYear.getSelectedItem() + " " + cmbMonth.getSelectedItem());
        parts.add("Department: " + getSelectedValue(cmbDepartment));
        if (empGroup.isVisible()) parts.add("Employee: " + getSelectedNip());
        if (statusGroup.isVisible()) parts.add("Status: " + getSelectedValue(cmbStatusFilter));
        if (leaveTypeGroup.isVisible()) parts.add("Leave Type: " + getSelectedValue(cmbLeaveType));
        return String.join("; ", parts);
    }

    private static String escapeCsv(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private String getSelectedValue(JComboBox<String> combo) {
        Object sel = combo.getSelectedItem();
        return sel != null ? sel.toString() : "All";
    }

    private String getSelectedNip() {
        Object sel = cmbEmployee.getSelectedItem();
        if (sel == null || "All".equals(sel.toString())) return "All";
        String s = sel.toString();
        int idx = s.indexOf(" - ");
        return idx > 0 ? s.substring(0, idx) : s;
    }

    private int getSelectedYear() {
        Object sel = cmbYear.getSelectedItem();
        return sel != null ? Integer.parseInt(sel.toString()) : LocalDate.now().getYear();
    }

    private int getSelectedMonth() {
        Object sel = cmbMonth.getSelectedItem();
        return sel != null ? Integer.parseInt(sel.toString().substring(0, 2)) : LocalDate.now().getMonthValue();
    }

    private String getDateStart() {
        String val = dateStart.getDateString();
        return val.isEmpty() ? LocalDate.now().withDayOfMonth(1).toString() : val;
    }

    private String getDateEnd() {
        String val = dateEnd.getDateString();
        return val.isEmpty() ? LocalDate.now().toString() : val;
    }
}
