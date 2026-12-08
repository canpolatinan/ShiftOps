package com.shiftops.dto;

import com.shiftops.entity.PatrolLog;

import java.time.LocalDateTime;

public record PatrolLogResponse(
        Long id,
        Long checkpointId,
        String checkpointName,
        Long userId,
        String username,
        String displayName,
        Long shiftAssignmentId,
        LocalDateTime visitedAt,
        String note
) {
    public static PatrolLogResponse from(PatrolLog log) {
        return new PatrolLogResponse(log.getId(), log.getCheckpoint().getId(),
                log.getCheckpoint().getName(), log.getUser().getId(),
                log.getUser().getUsername(), log.getUser().getDisplayName(),
                log.getShiftAssignment() == null ? null : log.getShiftAssignment().getId(),
                log.getVisitedAt(), log.getNote());
    }
}
