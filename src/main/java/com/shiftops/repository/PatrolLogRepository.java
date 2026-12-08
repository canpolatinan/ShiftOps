package com.shiftops.repository;

import com.shiftops.entity.PatrolLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PatrolLogRepository extends JpaRepository<PatrolLog, Long> {
}
