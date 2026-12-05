package com.pls.controller;

import com.pls.dto.request.CopySearchCriteria;
import com.pls.dto.response.CopyView;
import com.pls.dto.response.PageResponse;
import com.pls.dto.response.ProfileView;
import com.pls.service.DiscoveryFacade;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
public class DiscoveryController {

    private final DiscoveryFacade discoveryFacade;

    public DiscoveryController(DiscoveryFacade discoveryFacade) {
        this.discoveryFacade = discoveryFacade;
    }

    @GetMapping
    public PageResponse<ProfileView> searchUsers(@RequestParam @NotBlank String q,
                                                 @RequestParam(defaultValue = "0") @Min(0) int page,
                                                 @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return discoveryFacade.searchUsers(q, page, size);
    }

    @GetMapping("/{username}")
    public ProfileView getProfile(@PathVariable String username) {
        return discoveryFacade.getProfile(username);
    }

    @GetMapping("/{username}/copies")
    public PageResponse<CopyView> browseLibrary(
            @PathVariable String username,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "title") @Pattern(regexp = "title|author|dateAdded") String sort,
            @RequestParam(defaultValue = "asc") @Pattern(regexp = "asc|desc") String direction,
            CopySearchCriteria criteria) {
        return discoveryFacade.browseLibrary(username, criteria, page, size, sort, direction);
    }
}
