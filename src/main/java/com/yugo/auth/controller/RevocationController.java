package com.yugo.auth.controller;

import com.yugo.auth.dto.RevocationEntry;
import com.yugo.auth.repository.RevokedTokenRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Revocations", description = "Conductor device polls for revoked hold tokens to enforce offline.")
public class RevocationController {

    private final RevokedTokenRepository revokedTokenRepo;

    @GetMapping("/revocations")
    @Operation(
        summary = "Get revocations since timestamp",
        description = """
            Conductor devices call this when online to sync the revocation list.
            Pass the timestamp of the last successful sync via `since` param (ISO-8601).
            Returns all revocations after that point. Device stores locally and blocks
            matching holdIds during offline boarding.
            """
    )
    public List<RevocationEntry> getRevocations(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant since) {
        return revokedTokenRepo.findByRevokedAtAfter(since).stream()
                .map(r -> RevocationEntry.builder()
                        .userId(r.getUserId())
                        .holdId(r.getHoldId())
                        .reason(r.getReason())
                        .revokedAt(r.getRevokedAt())
                        .build())
                .toList();
    }
}
