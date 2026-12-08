package com.shiftops.service;

import com.shiftops.dto.IncidentRequest;
import com.shiftops.dto.IncidentResponse;
import com.shiftops.dto.IncidentStatusRequest;
import com.shiftops.entity.Incident;
import com.shiftops.entity.IncidentStatus;
import com.shiftops.entity.User;
import com.shiftops.repository.IncidentRepository;
import com.shiftops.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class IncidentService {

    private final IncidentRepository incidentRepository;
    private final UserRepository userRepository;

    public IncidentService(IncidentRepository incidentRepository, UserRepository userRepository) {
        this.incidentRepository = incidentRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<IncidentResponse> findAll() {
        return incidentRepository.findAll().stream().map(IncidentResponse::from).toList();
    }

    @Transactional
    public IncidentResponse create(IncidentRequest request, String username) {
        User reporter = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
        LocalDateTime occurredAt = request.occurredAt() == null ? LocalDateTime.now() : request.occurredAt();
        Incident incident = new Incident(request.title(), request.category(), request.priority(),
                IncidentStatus.OPEN, request.location(), request.description(), occurredAt, reporter);
        return IncidentResponse.from(incidentRepository.save(incident));
    }

    @Transactional
    public IncidentResponse updateStatus(Long id, IncidentStatusRequest request) {
        Incident incident = incidentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Incident not found"));
        incident.setStatus(request.status());
        return IncidentResponse.from(incident);
    }
}
