package com.shiftops.dto;

import com.shiftops.entity.Shift;

import java.time.LocalDateTime;

public record ShiftResponse(
        Long id,
        String title,
        String location,
        LocalDateTime startAt,
        LocalDateTime endAt,
        String notes,
        LocalDateTime createdAt
) {
    public static ShiftResponse from(Shift shift) {
        return new ShiftResponse(shift.getId(), shift.getTitle(), shift.getLocation(),
                shift.getStartAt(), shift.getEndAt(), shift.getNotes(), shift.getCreatedAt());
    }
}
