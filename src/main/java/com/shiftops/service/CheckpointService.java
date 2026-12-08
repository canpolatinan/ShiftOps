package com.shiftops.service;

import com.shiftops.dto.CheckpointRequest;
import com.shiftops.dto.CheckpointResponse;
import com.shiftops.entity.Checkpoint;
import com.shiftops.repository.CheckpointRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class CheckpointService {

    private final CheckpointRepository checkpointRepository;

    public CheckpointService(CheckpointRepository checkpointRepository) {
        this.checkpointRepository = checkpointRepository;
    }

    @Transactional(readOnly = true)
    public List<CheckpointResponse> findAll() {
        return checkpointRepository.findAll().stream().map(CheckpointResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public CheckpointResponse findById(Long id) {
        return CheckpointResponse.from(getCheckpoint(id));
    }

    @Transactional
    public CheckpointResponse create(CheckpointRequest request) {
        if (checkpointRepository.existsByNameIgnoreCase(request.name())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Checkpoint name already exists");
        }
        return CheckpointResponse.from(checkpointRepository.save(
                new Checkpoint(request.name(), request.locationDescription())));
    }

    @Transactional
    public CheckpointResponse update(Long id, CheckpointRequest request) {
        Checkpoint checkpoint = getCheckpoint(id);
        if (checkpointRepository.existsByNameIgnoreCaseAndIdNot(request.name(), id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Checkpoint name already exists");
        }
        checkpoint.setName(request.name());
        checkpoint.setLocationDescription(request.locationDescription());
        return CheckpointResponse.from(checkpoint);
    }

    @Transactional
    public CheckpointResponse setActive(Long id, boolean active) {
        Checkpoint checkpoint = getCheckpoint(id);
        checkpoint.setActive(active);
        return CheckpointResponse.from(checkpoint);
    }

    @Transactional
    public void delete(Long id) {
        checkpointRepository.delete(getCheckpoint(id));
    }

    private Checkpoint getCheckpoint(Long id) {
        return checkpointRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Checkpoint not found"));
    }
}
