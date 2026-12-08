package com.shiftops.controller;

import com.shiftops.dto.CheckpointRequest;
import com.shiftops.dto.CheckpointResponse;
import com.shiftops.service.CheckpointService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/checkpoints")
public class CheckpointController {

    private final CheckpointService checkpointService;

    public CheckpointController(CheckpointService checkpointService) {
        this.checkpointService = checkpointService;
    }

    @GetMapping
    public List<CheckpointResponse> findAll() {
        return checkpointService.findAll();
    }

    @GetMapping("/{id}")
    public CheckpointResponse findById(@PathVariable Long id) {
        return checkpointService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'SHIFT_SUPERVISOR')")
    public CheckpointResponse create(@Valid @RequestBody CheckpointRequest request) {
        return checkpointService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SHIFT_SUPERVISOR')")
    public CheckpointResponse update(@PathVariable Long id, @Valid @RequestBody CheckpointRequest request) {
        return checkpointService.update(id, request);
    }

    @PatchMapping("/{id}/active")
    @PreAuthorize("hasAnyRole('ADMIN', 'SHIFT_SUPERVISOR')")
    public CheckpointResponse setActive(@PathVariable Long id, @RequestBody ActiveRequest request) {
        return checkpointService.setActive(id, request.active());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long id) {
        checkpointService.delete(id);
    }

    public record ActiveRequest(boolean active) {
    }
}
