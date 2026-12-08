package com.shiftops.dto;

import com.shiftops.entity.IncidentCategory;
import com.shiftops.entity.IncidentPriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record IncidentRequest(
        @NotBlank @Size(max = 160) String title,
        @NotNull IncidentCategory category,
        @NotNull IncidentPriority priority,
        @NotBlank @Size(max = 200) String location,
        @NotBlank @Size(max = 4000) String description,
        LocalDateTime occurredAt
) {
}
