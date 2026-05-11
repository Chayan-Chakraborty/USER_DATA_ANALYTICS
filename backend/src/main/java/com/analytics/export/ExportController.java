package com.analytics.export;

import com.analytics.analytics.AnalyticsService;
import com.analytics.common.filter.EventFilter;
import com.analytics.common.filter.EventFilterSqlBuilder;
import com.analytics.funnel.FunnelService;
import com.analytics.funnel.dto.FunnelRequest;
import com.analytics.funnel.dto.FunnelResult;
import com.analytics.funnel.dto.FunnelStepResult;
import com.opencsv.CSVWriter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.StringWriter;

@RestController
@RequestMapping("/export")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','ANALYST')")
@Tag(name = "Export")
public class ExportController {

    private final AnalyticsService analytics;
    private final FunnelService funnels;

    @PostMapping(value = "/overview.csv", produces = "text/csv")
    public ResponseEntity<String> overview(@RequestBody EventFilter filter) {
        var f = EventFilterSqlBuilder.build(filter, "e");
        var series = analytics.dauSeries(f);
        StringWriter sw = new StringWriter();
        try (CSVWriter w = new CSVWriter(sw)) {
            w.writeNext(new String[] { "date", "dau" });
            for (var p : series)
                w.writeNext(new String[] { p.getDate().toString(), String.valueOf(p.getValue()) });
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        return csv("overview.csv", sw.toString());
    }

    @PostMapping(value = "/funnel.csv", produces = "text/csv")
    public ResponseEntity<String> funnel(@RequestBody FunnelRequest req) {
        FunnelResult r = funnels.compute(req);
        StringWriter sw = new StringWriter();
        try (CSVWriter w = new CSVWriter(sw)) {
            w.writeNext(
                    new String[] { "step", "event", "users", "convFromPrev", "convFromStart", "dropOff", "avgMin" });
            for (FunnelStepResult s : r.getSteps()) {
                w.writeNext(new String[] {
                        String.valueOf(s.getIndex()), s.getEventName(), String.valueOf(s.getUsers()),
                        String.format("%.4f", s.getConversionFromPrev()),
                        String.format("%.4f", s.getConversionFromStart()),
                        String.format("%.4f", s.getDropOffRate()),
                        s.getAvgMinutesFromPrev() == null ? "" : String.format("%.2f", s.getAvgMinutesFromPrev())
                });
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        return csv("funnel.csv", sw.toString());
    }

    private ResponseEntity<String> csv(String filename, String body) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(body);
    }
}
