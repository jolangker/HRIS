package hris.ui;

import hris.model.MasterData;
import hris.model.Staff;
import hris.model.report.ReportResult;
import hris.store.ReportsStore;
import hris.store.StaffStore;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import java.awt.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.*;

public class ReportsPanel extends JPanel {

    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(ReportsPanel.class.getName());

    private static final Color SECTION_BG = new Color(248, 249, 250);
    private static final Color EVEN_ROW_BG = Color.WHITE;
    private static final Color ODD_ROW_BG = new Color(248, 250, 252);
    private static final Color LABEL_COLOR = new Color(71, 85, 105);
    private static final Color TITLE_COLOR = new Color(15, 23, 42);
    private static final Color BORDER_COLOR = new Color(226, 232, 240);
    private static final Color STATUS_BG = new Color(249, 250, 251);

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
    private JTextField dateStart;
    private JTextField dateEnd;
    private JComboBox<String> cmbYear;
    private JComboBox<String> cmbMonth;
    private JComboBox<String> cmbDepartment;
    private JComboBox<String> cmbEmployee;
    private JComboBox<String> cmbStatusFilter;
    private JComboBox<String> cmbLeaveType;
    private JLabel lblStartDate;
    private JLabel lblEndDate;
    private JLabel lblYear;
    private JLabel lblMonth;
    private JLabel lblDepartment;
    private JLabel lblEmployee;
    private JLabel lblFilterStatus;
    private JLabel lblLeaveType;
    private JButton btnGenerate;
    private JButton btnExportCSV;
    private JButton btnExportPDF;
    private JButton btnExportExcel;

    private JPanel dateSection;
    private JPanel periodSection;
    private JPanel filtersSection;

    /**
     * Creates new form ReportsPanel
     */
    public ReportsPanel(ReportsStore reportsStore, StaffStore staffStore) {
        this.reportsStore = reportsStore;
        this.staffStore = staffStore;
        initComponents();
        postInit();
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {
        filterPanel = new javax.swing.JPanel();
        scrollPreview = new javax.swing.JScrollPane();
        tblPreview = new javax.swing.JTable();
        lblStatus = new javax.swing.JLabel();

        setLayout(new java.awt.BorderLayout());

        filterPanel.setBackground(new java.awt.Color(255, 255, 255));
        add(filterPanel, java.awt.BorderLayout.NORTH);

        tblPreview.setAutoResizeMode(javax.swing.JTable.AUTO_RESIZE_OFF);
        scrollPreview.setViewportView(tblPreview);
        add(scrollPreview, java.awt.BorderLayout.CENTER);

        lblStatus.setText("Ready");
        lblStatus.setBorder(javax.swing.BorderFactory.createEmptyBorder(4, 8, 4, 4));
        add(lblStatus, java.awt.BorderLayout.SOUTH);
    }// </editor-fold>//GEN-END:initComponents

    private void postInit() {
        configureTable();
        AppStyles.styleScrollPane(scrollPreview);

        lblStatus.setFont(new Font(AppStyles.FONT_FAMILY, Font.PLAIN, 12));
        lblStatus.setForeground(AppStyles.MUTED_TEXT);
        lblStatus.setOpaque(true);
        lblStatus.setBackground(STATUS_BG);
        lblStatus.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_COLOR),
                new EmptyBorder(8, 12, 8, 12)));

        createFilterComponents();
        layoutFilterPanel();
        populateCombos();
        addListeners();
        updateFilterVisibility();
    }

    private void configureTable() {
        tblPreview.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        tblPreview.setRowHeight(28);
        tblPreview.setGridColor(BORDER_COLOR);
        tblPreview.setSelectionBackground(new Color(59, 130, 246, 60));
        tblPreview.setSelectionForeground(new Color(15, 23, 42));
        tblPreview.setShowHorizontalLines(true);
        tblPreview.setShowVerticalLines(false);
        tblPreview.setIntercellSpacing(new Dimension(0, 0));
        tblPreview.setFont(new Font(AppStyles.FONT_FAMILY, Font.PLAIN, 13));

        JTableHeader header = tblPreview.getTableHeader();
        header.setFont(new Font(AppStyles.FONT_FAMILY, Font.BOLD, 12));
        header.setBackground(new Color(241, 243, 245));
        header.setForeground(new Color(71, 85, 105));
        header.setPreferredSize(new Dimension(0, 32));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR));

        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value,
                        isSelected, hasFocus, row, column);
                if (!isSelected) {
                    c.setBackground(row % 2 == 0 ? EVEN_ROW_BG : ODD_ROW_BG);
                }
                setBorder(BorderFactory.createEmptyBorder(2, 8, 2, 8));
                return c;
            }
        };
        renderer.setFont(new Font(AppStyles.FONT_FAMILY, Font.PLAIN, 13));
        tblPreview.setDefaultRenderer(Object.class, renderer);
    }

    private void createFilterComponents() {
        cmbReportType = new JComboBox<>(REPORT_TYPES);
        styleCombo(cmbReportType);

        dateStart = new JTextField(10);
        dateStart.setToolTipText("yyyy-MM-dd");
        styleField(dateStart);

        dateEnd = new JTextField(10);
        dateEnd.setToolTipText("yyyy-MM-dd");
        styleField(dateEnd);

        cmbYear = new JComboBox<>();
        styleCombo(cmbYear);

        cmbMonth = new JComboBox<>(MONTHS);
        styleCombo(cmbMonth);

        cmbDepartment = new JComboBox<>();
        styleCombo(cmbDepartment);

        cmbEmployee = new JComboBox<>();
        styleCombo(cmbEmployee);

        cmbStatusFilter = new JComboBox<>();
        styleCombo(cmbStatusFilter);

        cmbLeaveType = new JComboBox<>();
        styleCombo(cmbLeaveType);

        btnGenerate = new JButton("Generate");
        AppStyles.stylePrimaryButton(btnGenerate);

        btnExportCSV = new JButton("Export CSV");
        AppStyles.styleSuccessButton(btnExportCSV);

        btnExportPDF = new JButton("Preview PDF");
        AppStyles.styleSuccessButton(btnExportPDF); // Same styled green look or secondary styled
        btnExportPDF.setEnabled(false);
        btnExportPDF.setToolTipText("Preview report using JasperReports Viewer and save to PDF");

        btnExportExcel = new JButton("Excel");
        AppStyles.styleButton(btnExportExcel, AppStyles.SECONDARY);
        btnExportExcel.setEnabled(false);
        btnExportExcel.setToolTipText("Planned for Phase 2 (Apache POI).");

        Font lblFont = new Font(AppStyles.FONT_FAMILY, Font.PLAIN, 12);
        lblStartDate = buildLabel("Start Date:", lblFont);
        lblEndDate = buildLabel("End Date:", lblFont);
        lblYear = buildLabel("Year:", lblFont);
        lblMonth = buildLabel("Month:", lblFont);
        lblDepartment = buildLabel("Department:", lblFont);
        lblEmployee = buildLabel("Employee:", lblFont);
        lblFilterStatus = buildLabel("Status:", lblFont);
        lblLeaveType = buildLabel("Leave Type:", lblFont);
    }

    private JLabel buildLabel(String text, Font font) {
        JLabel label = new JLabel(text);
        label.setFont(font);
        label.setForeground(LABEL_COLOR);
        return label;
    }

    private void styleCombo(JComboBox<String> combo) {
        combo.setFont(new Font(AppStyles.FONT_FAMILY, Font.PLAIN, 12));
        combo.setBackground(Color.WHITE);
        combo.setBorder(BorderFactory.createLineBorder(BORDER_COLOR));
    }

    private void fitComboToContent(JComboBox<String> combo) {
        FontMetrics fm = combo.getFontMetrics(combo.getFont());
        int max = 0;
        for (int i = 0; i < combo.getItemCount(); i++) {
            int w = fm.stringWidth(combo.getItemAt(i));
            if (w > max) max = w;
        }
        combo.setPreferredSize(new Dimension(max + 36, 28));
    }

    private void styleField(JTextField field) {
        field.setFont(new Font(AppStyles.FONT_FAMILY, Font.PLAIN, 12));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_COLOR),
                new EmptyBorder(4, 8, 4, 8)));
        field.setBackground(Color.WHITE);
    }

    private void layoutFilterPanel() {
        filterPanel.setLayout(new BoxLayout(filterPanel, BoxLayout.Y_AXIS));
        filterPanel.setBorder(new EmptyBorder(16, 20, 12, 20));

        Font titleFont = new Font(AppStyles.FONT_FAMILY, Font.BOLD, 18);
        Font smallLabel = new Font(AppStyles.FONT_FAMILY, Font.BOLD, 10);

        // ── Header row: title + report type ──
        JPanel headerRow = new JPanel(new BorderLayout(12, 0));
        headerRow.setBackground(Color.WHITE);
        headerRow.setBorder(new EmptyBorder(0, 0, 14, 0));

        JLabel titleLabel = new JLabel("Reports");
        titleLabel.setFont(titleFont);
        titleLabel.setForeground(TITLE_COLOR);
        headerRow.add(titleLabel, BorderLayout.WEST);

        JPanel typePanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        typePanel.setBackground(Color.WHITE);
        JLabel typeLabel = new JLabel("Report Type");
        typeLabel.setFont(smallLabel);
        typeLabel.setForeground(LABEL_COLOR);
        typePanel.add(typeLabel);
        typePanel.add(cmbReportType);
        headerRow.add(typePanel, BorderLayout.EAST);

        filterPanel.add(headerRow);
        filterPanel.add(new JSeparator(SwingConstants.HORIZONTAL));

        // ── Date Range section ──
        dateSection = buildSection("DATE RANGE", new Component[]{
                lblStartDate, dateStart,
                buildSpacer(4),
                lblEndDate, dateEnd
        });
        filterPanel.add(dateSection);

        // ── Period section (Year/Month) ──
        periodSection = buildSection("PERIOD", new Component[]{
                lblYear, cmbYear,
                buildSpacer(4),
                lblMonth, cmbMonth
        });
        filterPanel.add(periodSection);

        // ── Filters section ──
        filtersSection = buildSection("FILTERS", new Component[]{
                lblDepartment, cmbDepartment,
                buildSpacer(6),
                lblEmployee, cmbEmployee,
                buildSpacer(6),
                lblFilterStatus, cmbStatusFilter,
                buildSpacer(6),
                lblLeaveType, cmbLeaveType
        });
        filterPanel.add(filtersSection);

        // ── Button row ──
        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        buttonRow.setBackground(Color.WHITE);
        buttonRow.setBorder(new EmptyBorder(4, 0, 0, 0));
        buttonRow.add(btnGenerate);
        buttonRow.add(btnExportCSV);
        buttonRow.add(btnExportPDF);
        buttonRow.add(btnExportExcel);
        filterPanel.add(buttonRow);
    }

    private JPanel buildSection(String title, Component[] children) {
        JPanel section = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        section.setBackground(SECTION_BG);
        section.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR),
                new EmptyBorder(10, 10, 10, 10)));

        Box content = Box.createHorizontalBox();
        JLabel label = new JLabel(title);
        label.setFont(new Font(AppStyles.FONT_FAMILY, Font.BOLD, 10));
        label.setForeground(LABEL_COLOR);
        label.setBorder(new EmptyBorder(0, 0, 0, 10));
        content.add(label);

        for (Component c : children) {
            content.add(c);
        }
        section.add(content);

        return section;
    }

    private Component buildSpacer(int width) {
        return Box.createHorizontalStrut(width);
    }

    private void populateCombos() {
        cmbDepartment.addItem("All");
        for (String dept : MasterData.getDepartments()) {
            cmbDepartment.addItem(dept);
        }
        fitComboToContent(cmbDepartment);

        cmbEmployee.addItem("All");
        for (Staff s : staffStore.getAll()) {
            cmbEmployee.addItem(s.getNip() + " - " + s.getFullName());
        }
        fitComboToContent(cmbEmployee);

        cmbLeaveType.addItem("All");
        for (String lt : MasterData.getLeaveTypes()) {
            cmbLeaveType.addItem(lt);
        }
        fitComboToContent(cmbLeaveType);

        int currentYear = LocalDate.now().getYear();
        for (int y = currentYear - 5; y <= currentYear + 5; y++) {
            cmbYear.addItem(String.valueOf(y));
        }
        cmbYear.setSelectedItem(String.valueOf(currentYear));
        fitComboToContent(cmbYear);

        cmbMonth.setSelectedIndex(LocalDate.now().getMonthValue() - 1);
        fitComboToContent(cmbMonth);

        dateStart.setText(LocalDate.now().withDayOfMonth(1).toString());
        dateEnd.setText(LocalDate.now().toString());
    }

    private void addListeners() {
        cmbReportType.addActionListener(e -> updateFilterVisibility());
        btnGenerate.addActionListener(e -> generateAndDisplay());
        btnExportCSV.addActionListener(e -> exportCSV());
        btnExportPDF.addActionListener(e -> exportPDF());
    }

    private void updateFilterVisibility() {
        int idx = cmbReportType.getSelectedIndex();

        dateSection.setVisible(idx == 0 || idx == 2 || idx == 4 || idx == 5 || idx == 6);
        periodSection.setVisible(idx == 1 || idx == 3);

        boolean empVisible = idx != 6 && idx != 8;
        lblEmployee.setVisible(empVisible);
        cmbEmployee.setVisible(empVisible);

        boolean statVisible = idx == 0 || idx == 4 || idx == 5 || idx == 7 || idx == 8;
        lblFilterStatus.setVisible(statVisible);
        cmbStatusFilter.setVisible(statVisible);

        boolean ltVisible = idx == 3 || idx == 4;
        lblLeaveType.setVisible(ltVisible);
        cmbLeaveType.setVisible(ltVisible);

        if (statVisible) {
            populateStatusCombo(idx);
        }

        revalidate();
        repaint();
    }

    private void populateStatusCombo(int reportIdx) {
        String currentSelection = cmbStatusFilter.getSelectedItem() != null
                ? cmbStatusFilter.getSelectedItem().toString() : "All";

        cmbStatusFilter.removeAllItems();
        cmbStatusFilter.addItem("All");

        String[] items;
        switch (reportIdx) {
            case 0:
                items = MasterData.getAttendanceStatuses().toArray(new String[0]);
                break;
            case 4:
            case 5:
                items = MasterData.getOvertimeStatuses().toArray(new String[0]);
                break;
            case 7:
            case 8:
                items = MasterData.getStatuses().toArray(new String[0]);
                break;
            default:
                items = new String[0];
        }
        for (String item : items) {
            cmbStatusFilter.addItem(item);
        }

        for (int i = 0; i < cmbStatusFilter.getItemCount(); i++) {
            if (cmbStatusFilter.getItemAt(i).equals(currentSelection)) {
                cmbStatusFilter.setSelectedIndex(i);
                break;
            }
        }
    }

    private void generateAndDisplay() {
        try {
            ReportResult result = generateReport();
            if (result == null || result.isEmpty()) {
                JOptionPane.showMessageDialog(ReportsPanel.this,
                        "No records match the selected filters.",
                        "Report Result", JOptionPane.INFORMATION_MESSAGE);
                tblPreview.setModel(new DefaultTableModel());
                currentResult = null;
                btnExportPDF.setEnabled(false);
                lblStatus.setText("No records found.");
                return;
            }
            displayResult(result);
        } catch (Exception ex) {
            logger.log(java.util.logging.Level.SEVERE, "Report generation failed", ex);
            JOptionPane.showMessageDialog(ReportsPanel.this,
                    "Failed to load report. Please check the database connection.",
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private ReportResult generateReport() {
        int idx = cmbReportType.getSelectedIndex();
        String dept = getSelectedValue(cmbDepartment);
        String nip = getSelectedNip();

        switch (idx) {
            case 0:
                return reportsStore.getDailyAttendanceReport(
                        getDateStart(), getDateEnd(), dept, nip, getSelectedValue(cmbStatusFilter));
            case 1:
                return reportsStore.getMonthlyAttendanceReport(
                        getSelectedYear(), getSelectedMonth(), dept, nip);
            case 2:
                return reportsStore.getLateAttendanceReport(
                        getDateStart(), getDateEnd(), dept, nip);
            case 3:
                return reportsStore.getLeaveBalanceReport(
                        getSelectedYear(), dept, nip, getSelectedValue(cmbLeaveType));
            case 4:
                return reportsStore.getLeaveUsageReport(
                        getDateStart(), getDateEnd(), dept, nip,
                        getSelectedValue(cmbStatusFilter), getSelectedValue(cmbLeaveType));
            case 5:
                return reportsStore.getOvertimeEmployeeReport(
                        getDateStart(), getDateEnd(), dept, nip, getSelectedValue(cmbStatusFilter));
            case 6:
                return reportsStore.getOvertimeDepartmentReport(
                        getDateStart(), getDateEnd(), dept);
            case 7:
                return reportsStore.getEmployeeListReport(
                        dept, nip, getSelectedValue(cmbStatusFilter), null);
            case 8:
                return reportsStore.getDepartmentDistributionReport(
                        dept, getSelectedValue(cmbStatusFilter));
            default:
                return null;
        }
    }

    private void displayResult(ReportResult result) {
        currentResult = result;
        String[] headers = result.getHeaders();
        List<Object[]> rows = result.getRows();

        DefaultTableModel model = new DefaultTableModel(headers, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };

        for (Object[] row : rows) {
            model.addRow(row);
        }

        tblPreview.setModel(model);
        autoResizeColumns();
        btnExportPDF.setEnabled(true);
        lblStatus.setText("\u25B6 " + rows.size() + " row(s) found");
    }

    private void autoResizeColumns() {
        for (int col = 0; col < tblPreview.getColumnCount(); col++) {
            int max = 60;
            TableColumn tc = tblPreview.getColumnModel().getColumn(col);

            TableCellRenderer hr = tc.getHeaderRenderer();
            if (hr == null) hr = tblPreview.getTableHeader().getDefaultRenderer();
            Component hc = hr.getTableCellRendererComponent(tblPreview,
                    tc.getHeaderValue(), false, false, 0, col);
            max = Math.max(max, hc.getPreferredSize().width);

            for (int row = 0; row < Math.min(tblPreview.getRowCount(), 100); row++) {
                TableCellRenderer r = tblPreview.getCellRenderer(row, col);
                Component c = r.getTableCellRendererComponent(tblPreview,
                        tblPreview.getValueAt(row, col), false, false, row, col);
                max = Math.max(max, c.getPreferredSize().width);
            }

            tc.setPreferredWidth(Math.min(max + 16, 500));
            tc.setMinWidth(50);
        }
    }

    private void exportCSV() {
        if (currentResult == null || currentResult.isEmpty()) {
            JOptionPane.showMessageDialog(ReportsPanel.this,
                    "No data to export. Generate the report first.",
                    "Export CSV", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String suggestedName = cmbReportType.getSelectedItem().toString().replace(" ", "_")
                + "_" + LocalDate.now() + ".csv";
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File(suggestedName));

        if (chooser.showSaveDialog(ReportsPanel.this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File file = chooser.getSelectedFile();
        try (OutputStreamWriter writer = new OutputStreamWriter(
                new FileOutputStream(file), StandardCharsets.UTF_8)) {

            writer.write('\ufeff');
            writer.write("Report: " + cmbReportType.getSelectedItem() + "\n");
            writer.write("Filters: " + buildFilterDescription() + "\n");
            writer.write("Generated: "
                    + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) + "\n");
            writer.write("\n");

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

            JOptionPane.showMessageDialog(ReportsPanel.this,
                    "CSV exported to:\n" + file.getAbsolutePath(),
                    "Export Successful", JOptionPane.INFORMATION_MESSAGE);

        } catch (IOException e) {
            JOptionPane.showMessageDialog(ReportsPanel.this,
                    "Failed to export CSV:\n" + e.getMessage(),
                    "Export Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void exportPDF() {
        if (currentResult == null || currentResult.isEmpty()) {
            JOptionPane.showMessageDialog(ReportsPanel.this,
                    "No data to preview/export. Generate the report first.",
                    "Export PDF", JOptionPane.WARNING_MESSAGE);
            return;
        }

        lblStatus.setText("Generating Report Preview...");
        
        SwingWorker<net.sf.jasperreports.engine.JasperPrint, Void> worker = new SwingWorker<>() {
            @Override
            protected net.sf.jasperreports.engine.JasperPrint doInBackground() throws Exception {
                hris.store.JasperExportService exportService = new hris.store.JasperExportService();
                String title = cmbReportType.getSelectedItem().toString();
                return exportService.getJasperPrint(currentResult, title, null);
            }

            @Override
            protected void done() {
                try {
                    net.sf.jasperreports.engine.JasperPrint jasperPrint = get();
                    lblStatus.setText("\u25B6 Previewing report...");
                    
                    // Show standard JasperReports Viewer Dialog
                    net.sf.jasperreports.view.JasperViewer viewer = new net.sf.jasperreports.view.JasperViewer(jasperPrint, false);
                    viewer.setTitle("DeskHR Report Preview - " + cmbReportType.getSelectedItem().toString());
                    viewer.setLocationRelativeTo(ReportsPanel.this);
                    viewer.setVisible(true);
                    
                } catch (Exception ex) {
                    logger.log(java.util.logging.Level.SEVERE, "Failed to preview PDF", ex);
                    lblStatus.setText("PDF Preview failed.");
                    JOptionPane.showMessageDialog(ReportsPanel.this,
                            "Failed to generate preview:\n" + ex.getMessage(),
                            "Preview Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private String escapeCsv(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private String buildFilterDescription() {
        List<String> parts = new ArrayList<>();
        if (lblStartDate.isVisible()) {
            parts.add("Period " + dateStart.getText() + " to " + dateEnd.getText());
        }
        if (lblYear.isVisible()) {
            parts.add("Year " + cmbYear.getSelectedItem());
        }
        if (lblMonth.isVisible()) {
            parts.add("Month " + cmbMonth.getSelectedItem());
        }
        parts.add("Department of " + getSelectedValue(cmbDepartment));
        if (lblEmployee.isVisible()) {
            parts.add("Employee: " + getSelectedNip());
        }
        if (lblFilterStatus.isVisible()) {
            parts.add("Status: " + getSelectedValue(cmbStatusFilter));
        }
        if (lblLeaveType.isVisible()) {
            parts.add("Leave Type: " + getSelectedValue(cmbLeaveType));
        }
        return String.join("; ", parts);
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
        if (sel == null) return LocalDate.now().getMonthValue();
        String s = sel.toString();
        return Integer.parseInt(s.substring(0, 2));
    }

    private String getDateStart() {
        String val = dateStart.getText().trim();
        return val.isEmpty() ? LocalDate.now().withDayOfMonth(1).toString() : val;
    }

    private String getDateEnd() {
        String val = dateEnd.getText().trim();
        return val.isEmpty() ? LocalDate.now().toString() : val;
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JPanel filterPanel;
    private javax.swing.JScrollPane scrollPreview;
    private javax.swing.JTable tblPreview;
    private javax.swing.JLabel lblStatus;
    // End of variables declaration//GEN-END:variables
}
