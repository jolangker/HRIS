package hris.model.report;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.sf.jasperreports.engine.data.JRMapCollectionDataSource;

public class JasperReportDataConverter {

    /**
     * Converts dynamic ReportResult into flat JRMapCollectionDataSource structure.
     * Generates standard column layouts, X-coordinates, and relative widths based on column size.
     */
    public static Map<String, Object> convert(ReportResult report, String title, String filterDescription, String dateGenerated) {
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("reportTitle", title);
        parameters.put("filterDescription", filterDescription != null ? filterDescription : "All");
        parameters.put("dateGenerated", dateGenerated);
        parameters.put("totalRows", report.getRowCount());
        parameters.put("exporterName", "System Administrator");
        parameters.put("signDate", "");

        String[] headers = report.getHeaders();
        int colCount = Math.min(headers.length, 12); // Limit to maximum of 12 columns
        parameters.put("colCount", colCount);

        List<String> colHeadersList = new ArrayList<>();
        for (int i = 0; i < colCount; i++) {
            colHeadersList.add(headers[i]);
        }
        parameters.put("colHeaders", colHeadersList);

        // Compute dynamic column widths and offsets
        // Total printable width of A4 Landscape inside margins is 802px.
        // We will assign widths based on typical sizes of headers.
        List<Integer> colWidths = calculateWidths(headers, colCount, 802);
        List<Integer> colPositions = calculatePositions(colWidths);

        parameters.put("colW", colWidths);
        parameters.put("colX", colPositions);

        return parameters;
    }

    public static JRMapCollectionDataSource createDataSource(ReportResult report) {
        List<Map<String, ?>> list = new ArrayList<>();
        String[] headers = report.getHeaders();
        int colCount = Math.min(headers.length, 12);

        for (Object[] row : report.getRows()) {
            Map<String, Object> rowMap = new HashMap<>();
            for (int i = 0; i < 15; i++) {
                String val = "";
                if (i < colCount && i < row.length && row[i] != null) {
                    val = row[i].toString();
                }
                rowMap.put("col" + i, val);
            }
            list.add(rowMap);
        }

        if (list.isEmpty()) {
            // Seeding an empty row to avoid rendering issues if empty
            Map<String, Object> rowMap = new HashMap<>();
            for (int i = 0; i < 15; i++) {
                rowMap.put("col" + i, "");
            }
            list.add(rowMap);
        }

        return new JRMapCollectionDataSource(list);
    }

    private static List<Integer> calculateWidths(String[] headers, int colCount, int totalWidth) {
        List<Integer> widths = new ArrayList<>();
        
        // Distribute widths based on simple weight heuristic of header name length and type
        int totalWeight = 0;
        int[] weights = new int[colCount];
        for (int i = 0; i < colCount; i++) {
            String header = headers[i].toLowerCase();
            int weight = 10; // default weight
            if (header.contains("name") || header.contains("reason") || header.contains("notes") || header.contains("address") || header.contains("email")) {
                weight = 20; // wide column
            } else if (header.contains("date") || header.contains("time") || header.contains("hours") || header.contains("duration") || header.contains("status")) {
                weight = 8; // compact column
            } else if (header.contains("nip") || header.contains("gender") || header.contains("year") || header.contains("phone")) {
                weight = 8; // compact column
            }
            weights[i] = weight;
            totalWeight += weight;
        }

        int allocated = 0;
        for (int i = 0; i < colCount; i++) {
            int w = (int) Math.round(((double) weights[i] / totalWeight) * totalWidth);
            widths.add(w);
            allocated += w;
        }

        // Adjust last column to fill exactly totalWidth
        int diff = totalWidth - allocated;
        if (diff != 0 && !widths.isEmpty()) {
            widths.set(widths.size() - 1, widths.get(widths.size() - 1) + diff);
        }

        return widths;
    }

    private static List<Integer> calculatePositions(List<Integer> widths) {
        List<Integer> positions = new ArrayList<>();
        int currentX = 0;
        for (int w : widths) {
            positions.add(currentX);
            currentX += w;
        }
        return positions;
    }
}
