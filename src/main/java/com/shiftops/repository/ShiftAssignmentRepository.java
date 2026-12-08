package com.shiftops.repository;

import com.shiftops.entity.ShiftAssignment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShiftAssignmentRepository extends JpaRepository<ShiftAssignment, Long> {
}
