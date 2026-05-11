package com.analytics.flowmap;

import com.analytics.flowmap.dto.FlowGraph;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/events")
@RequiredArgsConstructor
@Tag(name = "FlowMap")
public class FlowMapController {

    private final FlowMapService service;

    @GetMapping("/flow")
    public FlowGraph flow() {
        return service.getFlowGraph();
    }

    @PostMapping("/flow/reload")
    @PreAuthorize("hasRole('ADMIN')")
    public FlowGraph reload() {
        return service.reload();
    }
}
