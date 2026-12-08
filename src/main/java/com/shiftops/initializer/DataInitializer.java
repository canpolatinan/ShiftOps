package com.shiftops.initializer;

import com.shiftops.entity.AssignmentStatus;
import com.shiftops.entity.Checkpoint;
import com.shiftops.entity.Incident;
import com.shiftops.entity.IncidentCategory;
import com.shiftops.entity.IncidentPriority;
import com.shiftops.entity.IncidentStatus;
import com.shiftops.entity.PatrolLog;
import com.shiftops.entity.Role;
import com.shiftops.entity.Shift;
import com.shiftops.entity.ShiftAssignment;
import com.shiftops.entity.User;
import com.shiftops.repository.CheckpointRepository;
import com.shiftops.repository.IncidentRepository;
import com.shiftops.repository.PatrolLogRepository;
import com.shiftops.repository.ShiftAssignmentRepository;
import com.shiftops.repository.ShiftRepository;
import com.shiftops.repository.UserRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Component
@Profile("!prod")
public class DataInitializer implements ApplicationRunner {

    private final UserRepository userRepository;
    private final ShiftRepository shiftRepository;
    private final ShiftAssignmentRepository assignmentRepository;
    private final CheckpointRepository checkpointRepository;
    private final PatrolLogRepository patrolLogRepository;
    private final IncidentRepository incidentRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository,
                           ShiftRepository shiftRepository,
                           ShiftAssignmentRepository assignmentRepository,
                           CheckpointRepository checkpointRepository,
                           PatrolLogRepository patrolLogRepository,
                           IncidentRepository incidentRepository,
                           PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.shiftRepository = shiftRepository;
        this.assignmentRepository = assignmentRepository;
        this.checkpointRepository = checkpointRepository;
        this.patrolLogRepository = patrolLogRepository;
        this.incidentRepository = incidentRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepository.existsByUsername("admin")) {
            return;
        }

        userRepository.save(new User(
                "admin", passwordEncoder.encode("Admin@123"), "Sistem Yöneticisi", Role.ADMIN));
        User supervisor = userRepository.save(new User(
                "supervisor", passwordEncoder.encode("Supervisor@123"), "Ayşe Demir", Role.SHIFT_SUPERVISOR));
        User fieldStaff = userRepository.save(new User(
                "fieldstaff", passwordEncoder.encode("Field@123"), "Mehmet Yılmaz", Role.FIELD_STAFF));
        User secondFieldStaff = userRepository.save(new User(
                "fieldstaff2", passwordEncoder.encode("Field@123"), "Ece Kaya", Role.FIELD_STAFF));

        LocalDateTime now = LocalDateTime.now();
        Shift dayShift = shiftRepository.save(new Shift(
                "Gündüz Operasyonu", "Merkez Kampüs",
                now.minusHours(2), now.plusHours(6), "Ana tesis gündüz saha görevi."));
        Shift eveningShift = shiftRepository.save(new Shift(
                "Akşam Operasyonu", "Merkez Kampüs",
                now.plusHours(7), now.plusHours(15), "Akşam giriş ve çevre kontrolü."));
        shiftRepository.save(new Shift(
                "Yedek Vardiya", "Depo Bölgesi",
                now.plusDays(1), now.plusDays(1).plusHours(8), "Henüz personele atanmamış vardiya."));

        ShiftAssignment activeAssignment = new ShiftAssignment(dayShift, fieldStaff, AssignmentStatus.CHECKED_IN);
        activeAssignment.setCheckInAt(now.minusHours(2).plusMinutes(8));
        assignmentRepository.save(activeAssignment);
        assignmentRepository.save(new ShiftAssignment(eveningShift, secondFieldStaff, AssignmentStatus.SCHEDULED));

        Checkpoint entrance = checkpointRepository.save(new Checkpoint("A Girişi", "Ana bina doğu girişi"));
        Checkpoint gate = checkpointRepository.save(new Checkpoint("B Kapısı", "Kampüs kuzey araç kapısı"));
        checkpointRepository.save(new Checkpoint("Sunucu Odası", "Ana bina, -1. kat"));

        patrolLogRepository.save(new PatrolLog(
                entrance, fieldStaff, activeAssignment, now.minusMinutes(35), "Giriş ve kart okuyucu kontrol edildi."));
        patrolLogRepository.save(new PatrolLog(
                gate, fieldStaff, activeAssignment, now.minusMinutes(12), "Kapı kilidi ve çevre kontrolü tamamlandı."));

        incidentRepository.save(new Incident(
                "Kuzey kapısında arızalı aydınlatma",
                IncidentCategory.EQUIPMENT_FAILURE,
                IncidentPriority.MEDIUM,
                IncidentStatus.OPEN,
                "B Kapısı",
                "Kuzey girişindeki aydınlatma çalışmıyor; teknik ekibin kontrol etmesi gerekiyor.",
                now.minusMinutes(20),
                fieldStaff));
        incidentRepository.save(new Incident(
                "Ziyaretçi kartı gecikmesi",
                IncidentCategory.DELAY,
                IncidentPriority.LOW,
                IncidentStatus.IN_PROGRESS,
                "A Girişi",
                "Ziyaretçi kartı teslimindeki gecikme vardiya sorumlusuna iletildi.",
                now.minusHours(1),
                supervisor));
    }
}
