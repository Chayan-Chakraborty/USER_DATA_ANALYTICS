package com.analytics.flowmap;

import com.analytics.flowmap.dto.FlowGraph;
import com.analytics.flowmap.dto.FlowNode;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.util.*;

/**
 * Reads CleverTap_Event_Hierarchy.xlsx from the classpath.
 * Expected sheet layout (typical CleverTap export):
 * Column A: Module (root level)
 * Column B: Section (level 2)
 * Column C: Event group (level 3)
 * Column D: Event name (leaf)
 * Empty cells inherit the value from the row above (CleverTap merges visually).
 *
 * The parser is lenient: any number of columns is supported; the rightmost
 * non-empty column on a row is treated as the leaf event.
 */
@Service
@Slf4j
public class FlowMapService {

    @Value("${app.flowmap.excel-path}")
    private String excelPath;

    private final ResourceLoader resourceLoader;
    private FlowGraph cached;

    public FlowMapService(ResourceLoader rl) {
        this.resourceLoader = rl;
    }

    @PostConstruct
    void warm() {
        try {
            cached = load();
        } catch (Exception e) {
            log.warn("Flow map excel not available ({}); /events/flow will return empty graph until file is provided.",
                    e.getMessage());
            cached = new FlowGraph(List.of(), List.of(), List.of());
        }
    }

    @Cacheable("flowMap")
    public FlowGraph getFlowGraph() {
        return cached != null ? cached : new FlowGraph(List.of(), List.of(), List.of());
    }

    public FlowGraph reload() {
        try {
            cached = load();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to reload flow map: " + e.getMessage(), e);
        }
        return cached;
    }

    private FlowGraph load() throws IOException {
        Resource res = resourceLoader.getResource(excelPath);
        if (!res.exists())
            throw new IOException("Excel not found at " + excelPath);

        List<FlowNode> roots = new ArrayList<>();
        Map<String, FlowNode> byPath = new LinkedHashMap<>();
        List<FlowGraph.FlowGraphNode> flat = new ArrayList<>();
        List<FlowGraph.FlowGraphEdge> edges = new ArrayList<>();

        try (InputStream is = res.getInputStream(); Workbook wb = new XSSFWorkbook(is)) {
            Sheet sheet = wb.getSheetAt(0);
            int firstRow = sheet.getFirstRowNum();
            int lastRow = sheet.getLastRowNum();
            String[] inherited = new String[16];

            for (int r = firstRow + 1; r <= lastRow; r++) { // skip header
                Row row = sheet.getRow(r);
                if (row == null)
                    continue;
                int last = row.getLastCellNum();
                List<String> cols = new ArrayList<>();
                for (int c = 0; c < last; c++) {
                    String v = cellString(row.getCell(c));
                    if (v == null || v.isBlank())
                        v = inherited[c];
                    else
                        inherited[c] = v;
                    cols.add(v);
                    // Reset deeper inheritance when this column changed
                }
                // Remove trailing nulls
                while (!cols.isEmpty() && (cols.get(cols.size() - 1) == null || cols.get(cols.size() - 1).isBlank())) {
                    cols.remove(cols.size() - 1);
                }
                if (cols.isEmpty())
                    continue;

                String module = cols.get(0);
                FlowNode parent = null;
                StringBuilder pathKey = new StringBuilder();
                for (int depth = 0; depth < cols.size(); depth++) {
                    String label = cols.get(depth);
                    if (label == null || label.isBlank())
                        continue;
                    if (pathKey.length() > 0)
                        pathKey.append(" / ");
                    pathKey.append(label);
                    String id = slug(pathKey.toString());
                    FlowNode node = byPath.get(pathKey.toString());
                    if (node == null) {
                        node = new FlowNode(id, label, module, depth, new ArrayList<>());
                        byPath.put(pathKey.toString(), node);
                        flat.add(new FlowGraph.FlowGraphNode(id, label, module, depth));
                        if (parent == null)
                            roots.add(node);
                        else {
                            parent.getChildren().add(node);
                            edges.add(new FlowGraph.FlowGraphEdge(parent.getId() + "->" + id, parent.getId(), id));
                        }
                    }
                    parent = node;
                }
            }
        }
        log.info("Loaded flow map: {} nodes, {} edges", flat.size(), edges.size());
        return new FlowGraph(roots, flat, edges);
    }

    private static String cellString(Cell cell) {
        if (cell == null)
            return null;
        return switch (cell.getCellType()) {
            case STRING -> cell.getStringCellValue().trim();
            case NUMERIC -> String.valueOf((long) cell.getNumericCellValue());
            case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());
            case FORMULA -> {
                try {
                    yield cell.getStringCellValue().trim();
                } catch (Exception e) {
                    yield String.valueOf(cell.getNumericCellValue());
                }
            }
            default -> null;
        };
    }

    private static String slug(String s) {
        return s.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
    }
}
