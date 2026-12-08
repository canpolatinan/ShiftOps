package com.shiftops.service;

import com.shiftops.dto.PatrolLogRequest;
import com.shiftops.dto.PatrolLogResponse;
import com.shiftops.entity.Checkpoint;
import com.shiftops.entity.PatrolLog;
import com.shiftops.entity.ShiftAssignment;
import com.shiftops.entity.User;
import com.shiftops.repository.CheckpointRepository;
import com.shiftops.repository.PatrolLogRepository;
import com.shiftops.repository.ShiftAssignmentRepository;
import com.shiftops.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class PatrolLogService {

    private final PatrolLogRepository patrolLogRepository;
    private final CheckpointRepository checkpointRepository;
    private final ShiftAssignmentRepository assignmentRepository;
    private final UserRepository userRepository;

    public PatrolLogService(PatrolLogRepository patrolLogRepository, CheckpointRepository checkpointRepository,
                            ShiftAssignmentRepository assignmentRepository, UserRepository userRepository) {
        this.patrolLogRepository = patrolLogRepository;
        this.checkpointRepository = checkpointRepository;
        this.assignmentRepository = assignmentRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<PatrolLogResponse> findAll() {
        return patrolLogRepository.findAll().stream().map(PatrolLogResponse::from).toList();
    }

    @Transactional
    public PatrolLogResponse create(PatrolLogRequest request, String username) {
        Checkpoint checkpoint = checkpointRepository.findById(request.checkpointId())
                .filter(Checkpoint::isActive)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Active checkpoint not found"));
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
        ShiftAssignment assignment = request.shiftAssignmentId() == null ? null
                : assignmentRepository.findById(request.shiftAssignmentId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Shift assignment not found"));
        LocalDateTime visitedAt = request.visitedAt() == null ? LocalDateTime.now() : request.visitedAt();
        PatrolLog log = patrolLogRepository.save(
                new PatrolLog(checkpoint, user, assignment, visitedAt, request.note()));
        return PatrolLogResponse.from(log);
    }
}
