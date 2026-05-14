package hris.model.report;

import java.util.List;

public class ReportResult {
    private final String[] headers;
    private final List<Object[]> rows;

    public ReportResult(String[] headers, List<Object[]> rows) {
        this.headers = headers;
        this.rows = rows;
    }

    public String[] getHeaders() { return headers; }
    public List<Object[]> getRows() { return rows; }
    public boolean isEmpty() { return rows == null || rows.isEmpty(); }
    public int getRowCount() { return rows == null ? 0 : rows.size(); }
}
