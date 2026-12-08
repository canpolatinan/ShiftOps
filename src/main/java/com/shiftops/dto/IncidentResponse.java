package com.shiftops.dto;

import com.shiftops.entity.Incident;
import com.shiftops.entity.IncidentCategory;
import com.shiftops.entity.IncidentPriority;
import com.shiftops.entity.IncidentStatus;

import java.time.LocalDateTime;

public record IncidentResponse(
        Long id,
        String title,
        IncidentCategory category,
        IncidentPriority priority,
        IncidentStatus status,
        String location,
        String description,
        LocalDateTime occurredAt,
        Long reportedById,
        String reportedByUsername,
        String reportedByName,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static IncidentResponse from(Incident incident) {
        return new IncidentResponse(incident.getId(), incident.getTitle(), incident.getCategory(),
                incident.getPriority(), incident.getStatus(), incident.getLocation(),
                incident.getDescription(), incident.getOccurredAt(),
                incident.getReportedBy().getId(), incident.getReportedBy().getUsername(),
                incident.getReportedBy().getDisplayName(), incident.getCreatedAt(),
                incident.getUpdatedAt());
    }
}
