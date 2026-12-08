package com.shiftops.service;

import com.shiftops.dto.ShiftRequest;
import com.shiftops.dto.ShiftResponse;
import com.shiftops.entity.Shift;
import com.shiftops.repository.ShiftRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ShiftService {

    private final ShiftRepository shiftRepository;

    public ShiftService(ShiftRepository shiftRepository) {
        this.shiftRepository = shiftRepository;
    }

    @Transactional(readOnly = true)
    public List<ShiftResponse> findAll() {
        return shiftRepository.findAll().stream().map(ShiftResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public ShiftResponse findById(Long id) {
        return ShiftResponse.from(getShift(id));
    }

    @Transactional
    public ShiftResponse create(ShiftRequest request) {
        validateTimes(request.startAt(), request.endAt());
        return ShiftResponse.from(shiftRepository.save(new Shift(request.title(), request.location(),
                request.startAt(), request.endAt(), request.notes())));
    }

    @Transactional
    public ShiftResponse update(Long id, ShiftRequest request) {
        validateTimes(request.startAt(), request.endAt());
        Shift shift = getShift(id);
        shift.setTitle(request.title());
        shift.setLocation(request.location());
        shift.setStartAt(request.startAt());
        shift.setEndAt(request.endAt());
        shift.setNotes(request.notes());
        return ShiftResponse.from(shift);
    }

    @Transactional
    public void delete(Long id) {
        shiftRepository.delete(getShift(id));
    }

    private Shift getShift(Long id) {
        return shiftRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Shift not found"));
    }

    private void validateTimes(java.time.LocalDateTime startAt, java.time.LocalDateTime endAt) {
        if (!endAt.isAfter(startAt)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Shift end must be after its start");
        }
    }
}
