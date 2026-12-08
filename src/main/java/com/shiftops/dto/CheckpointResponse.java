package com.shiftops.dto;

import com.shiftops.entity.Checkpoint;

import java.time.LocalDateTime;

public record CheckpointResponse(
        Long id,
        String name,
        String locationDescription,
        boolean active,
        LocalDateTime createdAt
) {
    public static CheckpointResponse from(Checkpoint checkpoint) {
        return new CheckpointResponse(checkpoint.getId(), checkpoint.getName(),
                checkpoint.getLocationDescription(), checkpoint.isActive(), checkpoint.getCreatedAt());
    }
}
