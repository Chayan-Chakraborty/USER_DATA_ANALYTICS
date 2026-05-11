package com.analytics.user;

import com.analytics.common.web.PageResponse;
import com.analytics.user.dto.UserEvent;
import com.analytics.user.dto.UserProfile;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
@Tag(name = "Users")
public class UserController {

    private final UserService service;

    @GetMapping
    public PageResponse<UserProfile> search(@RequestParam(required = false) String phone,
            @RequestParam(required = false) String city,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.search(phone, city, page, size);
    }

    @GetMapping("/{id}")
    public UserProfile profile(@PathVariable("id") String userId) {
        return service.profile(userId);
    }

    @GetMapping("/{id}/timeline")
    public PageResponse<UserEvent> timeline(@PathVariable("id") String userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return service.timeline(userId, page, size);
    }
}
