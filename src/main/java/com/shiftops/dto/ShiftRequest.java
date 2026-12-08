package com.shiftops.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record ShiftRequest(
        @NotBlank @Size(max = 120) String title,
        @NotBlank @Size(max = 160) String location,
        @NotNull LocalDateTime startAt,
        @NotNull LocalDateTime endAt,
        @Size(max = 500) String notes
) {
}
