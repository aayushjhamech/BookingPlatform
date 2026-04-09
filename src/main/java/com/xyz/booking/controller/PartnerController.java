package com.xyz.booking.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/partner")
public class PartnerController {

    @GetMapping("/dashboard")
    @PreAuthorize("hasAnyRole('PARTNER', 'ADMIN')")
    public ResponseEntity<Map<String, Object>> dashboard() {
        return ResponseEntity.ok(Map.of(
                "message", "Partner dashboard access granted",
                "capabilities", new String[]{"create-show", "update-show", "delete-show", "seat-inventory"}
        ));
    }
}