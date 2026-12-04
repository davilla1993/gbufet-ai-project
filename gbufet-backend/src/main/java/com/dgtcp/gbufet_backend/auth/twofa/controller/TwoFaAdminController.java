package com.dgtcp.gbufet_backend.auth.twofa.controller;

import com.dgtcp.gbufet_backend.auth.twofa.dto.TwoFaStatusDTO;
import com.dgtcp.gbufet_backend.auth.twofa.service.TwoFaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/2fa")
@RequiredArgsConstructor
public class TwoFaAdminController {

    private final TwoFaService twoFaService;

    @GetMapping("/status")
    @PreAuthorize("hasAuthority('2fa:manage')")
    public ResponseEntity<TwoFaStatusDTO> getStatus() {
        return ResponseEntity.ok(TwoFaStatusDTO.builder()
                .enabled(twoFaService.isEnabled())
                .build());
    }

    @PatchMapping("/toggle")
    @PreAuthorize("hasAuthority('2fa:manage')")
    public ResponseEntity<TwoFaStatusDTO> toggle(@Valid @RequestBody TwoFaStatusDTO dto) {
        twoFaService.setEnabled(dto.getEnabled());
        return ResponseEntity.ok(TwoFaStatusDTO.builder()
                .enabled(twoFaService.isEnabled())
                .build());
    }
}