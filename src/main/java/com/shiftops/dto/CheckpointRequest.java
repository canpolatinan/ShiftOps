package com.shiftops.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CheckpointRequest(
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Size(max = 240) String locationDescription
) {
}
