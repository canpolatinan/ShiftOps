package com.shiftops.controller;

import com.shiftops.dto.PatrolLogRequest;
import com.shiftops.dto.PatrolLogResponse;
import com.shiftops.service.PatrolLogService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/patrol-logs")
public class PatrolLogController {

    private final PatrolLogService patrolLogService;

    public PatrolLogController(PatrolLogService patrolLogService) {
        this.patrolLogService = patrolLogService;
    }

    @GetMapping
    public List<PatrolLogResponse> findAll() {
        return patrolLogService.findAll();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PatrolLogResponse create(@Valid @RequestBody PatrolLogRequest request, Authentication authentication) {
        return patrolLogService.create(request, authentication.getName());
    }
}
