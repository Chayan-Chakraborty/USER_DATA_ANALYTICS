package com.analytics.funnel;

import com.analytics.funnel.dto.FunnelRequest;
import com.analytics.funnel.dto.FunnelResult;
import com.analytics.funnel.entity.SavedFunnel;
import com.analytics.funnel.entity.SavedFunnelRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/funnels")
@RequiredArgsConstructor
@Tag(name = "Funnels")
public class FunnelController {

    private final FunnelService service;
    private final SavedFunnelRepository repo;
    private final ObjectMapper mapper;

    @PostMapping("/compute")
    public FunnelResult compute(@Valid @RequestBody FunnelRequest req) {
        return service.compute(req);
    }

    /** Compare two funnel definitions (e.g. month over month). */
    @PostMapping("/compare")
    public Map<String, FunnelResult> compare(@RequestBody Map<String, FunnelRequest> body) {
        FunnelRequest a = body.get("a");
        FunnelRequest b = body.get("b");
        if (a == null || b == null)
            throw new IllegalArgumentException("Provide 'a' and 'b'");
        return Map.of("a", service.compute(a), "b", service.compute(b));
    }

    @GetMapping
    public List<SavedFunnel> list(@AuthenticationPrincipal Object principal) {
        return repo.findByOwnerOrderByCreatedAtDesc(principal == null ? "anonymous" : principal.toString());
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','ANALYST')")
    public SavedFunnel save(@RequestBody SaveBody body,
            @AuthenticationPrincipal Object principal) throws JsonProcessingException {
        SavedFunnel f = SavedFunnel.builder()
                .name(body.name())
                .module(body.module())
                .owner(principal == null ? "anonymous" : principal.toString())
                .definitionJson(mapper.writeValueAsString(body.definition()))
                .build();
        return repo.save(f);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long id) {
        repo.deleteById(id);
    }

    public record SaveBody(String name, String module, FunnelRequest definition) {
    }
}
