package hris.store;

import hris.model.report.ReportResult;
import java.io.File;
import net.sf.jasperreports.engine.JasperPrint;

public interface ReportExportService {
    /**
     * Compiles, builds and exports the given ReportResult to a physical PDF file.
     */
    void exportToPdf(ReportResult report, String title, String filterDescription, File targetFile) throws Exception;

    /**
     * Generates a filled JasperPrint object ready for previewing.
     */
    JasperPrint getJasperPrint(ReportResult report, String title, String filterDescription) throws Exception;
}
