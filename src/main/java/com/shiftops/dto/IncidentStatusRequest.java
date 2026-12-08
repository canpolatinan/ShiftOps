package com.shiftops.dto;

import com.shiftops.entity.IncidentStatus;
import jakarta.validation.constraints.NotNull;

public record IncidentStatusRequest(@NotNull IncidentStatus status) {
}
