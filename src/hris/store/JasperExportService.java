package hris.store;

import hris.model.report.ReportResult;
import hris.model.report.JasperReportDataConverter;
import java.io.File;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Map;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.data.JRMapCollectionDataSource;

public class JasperExportService implements ReportExportService {

    private static JasperReport cachedReport = null;

    private synchronized JasperReport getCompiledReport() throws Exception {
        if (cachedReport == null) {
            String resourcePath = "/hris/resources/templates/generic_report.jrxml";
            try (InputStream is = getClass().getResourceAsStream(resourcePath)) {
                if (is == null) {
                    throw new RuntimeException("Jasper JRXML template not found at resource path: " + resourcePath);
                }
                cachedReport = JasperCompileManager.compileReport(is);
            }
        }
        return cachedReport;
    }

    @Override
    public JasperPrint getJasperPrint(ReportResult report, String title, String filterDescription) throws Exception {
        if (report == null) {
            throw new IllegalArgumentException("ReportResult cannot be null");
        }

        JasperReport jasperReport = getCompiledReport();
        String dateGenerated = new SimpleDateFormat("dd MMMM yyyy", new java.util.Locale("id", "ID")).format(new Date());
        String signDate = new SimpleDateFormat("dd MMMM yyyy", new java.util.Locale("id", "ID")).format(new Date());

        Map<String, Object> parameters = JasperReportDataConverter.convert(report, title, filterDescription, dateGenerated);
        
        // Inject current user for the signature footer block
        String exporterName = "System Administrator";
        hris.auth.AuthSession session = hris.auth.AuthSession.getInstance();
        if (session.isLoggedIn() && session.getCurrentUser() != null) {
            exporterName = session.getCurrentUser().getFullName();
        }
        parameters.put("exporterName", exporterName);
        parameters.put("signDate", signDate);

        JRMapCollectionDataSource dataSource = JasperReportDataConverter.createDataSource(report);

        return JasperFillManager.fillReport(jasperReport, parameters, dataSource);
    }

    @Override
    public void exportToPdf(ReportResult report, String title, String filterDescription, File targetFile) throws Exception {
        JasperPrint jasperPrint = getJasperPrint(report, title, filterDescription);
        
        // Ensure parent directories exist
        File parent = targetFile.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }

        JasperExportManager.exportReportToPdfFile(jasperPrint, targetFile.getAbsolutePath());
    }
}
