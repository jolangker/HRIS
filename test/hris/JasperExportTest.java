package hris;

import hris.model.report.ReportResult;
import hris.store.JasperExportService;
import hris.store.ReportsStore;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class JasperExportTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        System.out.println("=== JasperExportService Tests ===");

        try {
            testExportWithRealData();
            testExportWithEmptyResult();
        } catch (Exception ex) {
            ex.printStackTrace();
            failed++;
        }

        System.out.println("\nResults: " + passed + " passed, " + failed + " failed");
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void check(String testName, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("  PASS: " + testName);
        } else {
            failed++;
            System.out.println("  FAIL: " + testName);
        }
    }

    private static void testExportWithRealData() throws Exception {
        System.out.println("\n-- Export with Mock / Real Data --");
        String[] headers = {"NIP", "Full Name", "Department", "Role", "Status"};
        List<Object[]> rows = new ArrayList<>();
        rows.add(new Object[]{"EMP001", "Bayu", "Operations", "Admin", "Active"});
        rows.add(new Object[]{"EMP002", "Nabillah Hasan", "Finance", "Staff", "Active"});
        rows.add(new Object[]{"EMP003", "Alfi Alifvia", "Legal", "Staff", "Active"});

        ReportResult result = new ReportResult(headers, rows);
        JasperExportService service = new JasperExportService();

        File testFile = new File("build/test-report-real.pdf");
        if (testFile.exists()) {
            testFile.delete();
        }

        service.exportToPdf(result, "Employee Demographics Report", "Department=All, Status=All", testFile);
        check("Real data PDF file created", testFile.exists());
        check("Real data PDF file is non-empty", testFile.length() > 0);

        net.sf.jasperreports.engine.JasperPrint print = service.getJasperPrint(result, "Employee Demographics Report", "Department=All, Status=All");
        check("JasperPrint object is non-null", print != null);
        check("JasperPrint contains correct page count", print.getPages().size() > 0);
    }

    private static void testExportWithEmptyResult() throws Exception {
        System.out.println("\n-- Export with Empty Result --");
        String[] headers = {"Date", "NIP", "Name", "Clock In", "Clock Out"};
        List<Object[]> rows = new ArrayList<>();

        ReportResult result = new ReportResult(headers, rows);
        JasperExportService service = new JasperExportService();

        File testFile = new File("build/test-report-empty.pdf");
        if (testFile.exists()) {
            testFile.delete();
        }

        service.exportToPdf(result, "Empty Daily Attendance Report", "Date Range=2099-01-01 to 2099-01-31", testFile);
        check("Empty data PDF file created", testFile.exists());
        check("Empty data PDF file is non-empty", testFile.length() > 0);
    }
}
