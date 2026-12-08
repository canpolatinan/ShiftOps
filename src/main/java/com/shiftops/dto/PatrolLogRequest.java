package com.shiftops.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record PatrolLogRequest(
        @NotNull Long checkpointId,
        Long shiftAssignmentId,
        LocalDateTime visitedAt,
        @Size(max = 500) String note
) {
}
