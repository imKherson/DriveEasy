package org.example.driveeasy.Service;

import org.example.driveeasy.Entity.Car;
import org.example.driveeasy.Entity.TestDrive;
import org.example.driveeasy.Entity.User;
import org.example.driveeasy.Repository.TestDriveRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Transactional
public class TestDriveService {

    private final TestDriveRepository testDriveRepository;
    private final NotificationService notificationService;
    private final org.example.driveeasy.Repository.UserRepository userRepository;

    @Autowired
    public TestDriveService(TestDriveRepository testDriveRepository,
                            NotificationService notificationService,
                            org.example.driveeasy.Repository.UserRepository userRepository) {
        this.testDriveRepository = testDriveRepository;
        this.notificationService = notificationService;
        this.userRepository = userRepository;
    }

    public TestDrive bookTestDrive(TestDrive testDrive) {
        if (testDrive.getAppointmentDate() == null) {
            throw new IllegalArgumentException("Appointment date is required");
        }
        if (testDrive.getAppointmentTime() == null) {
            throw new IllegalArgumentException("Appointment time is required");
        }
        if (testDrive.getAppointmentDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Appointment date cannot be in the past");
        }
        if (!"ACTIVE".equals(testDrive.getCar().getStatus())) {
            throw new IllegalStateException("This vehicle is no longer available for test drives");
        }

        boolean conflict = testDriveRepository.existsTimeConflict(
                testDrive.getCar(),
                testDrive.getAppointmentDate(),
                testDrive.getAppointmentTime(),
                null
        );
        if (conflict) {
            throw new IllegalStateException("This time slot is already booked by another user. Please select a different time.");
        }

        testDrive.setStatus("PENDING");
        TestDrive saved = testDriveRepository.save(testDrive);

        String carName = saved.getCar().getMake() + " " + saved.getCar().getModel();
        String buyerName = saved.getUser().getUsername();
        String scheduleInfo = saved.getAppointmentDate() + " at " + saved.getAppointmentTime();

        // 1. 通知车主（Seller）有人预约试驾他的车
        notificationService.sendNotification(
                saved.getCar().getSeller(),
                "New Test Drive Request",
                buyerName + " requested a test drive for your " + carName + " on " + scheduleInfo + ".",
                "/cars/detail/" + saved.getCar().getId()
        );

        // 2. 通知所有管理员（Admin）有待审批的试驾预约
        List<User> admins = userRepository.findByRole("ADMIN");
        for (User admin : admins) {
            // 如果管理员恰好就是车主本人，避免重复发两条通知
            if (!admin.getId().equals(saved.getCar().getSeller().getId())) {
                notificationService.sendNotification(
                        admin,
                        "Pending Test Drive Approval",
                        buyerName + " booked a test drive for " + carName + " on " + scheduleInfo + ".",
                        "/admin/testDriveManage"
                );
            }
        }

        return saved;
    }

    public List<String> getBookedTimeSlots(Car car, LocalDate date) {
        List<LocalTime> times = testDriveRepository.findBookedTimesByCarAndDate(car, date);
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("HH:mm");
        return times.stream().map(t -> t.format(formatter)).collect(Collectors.toList());
    }

    public Optional<TestDrive> getTestDriveById(Long id) { return testDriveRepository.findById(id); }
    public List<TestDrive> getAllTestDrives() { return testDriveRepository.findAll(); }
    public List<TestDrive> getTestDrivesByUser(User user) { return testDriveRepository.findByUserOrderByAppointmentDateDesc(user); }
    public List<TestDrive> getPendingTestDrives() { return testDriveRepository.findByStatusOrderByCreatedAtDesc("PENDING"); }

    public TestDrive approveTestDrive(Long id, Long adminId, String remarks) {
        TestDrive testDrive = testDriveRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Test drive not found with id: " + id));

        if (!testDrive.isPending()) {
            throw new RuntimeException("Only pending test drives can be approved");
        }

        testDrive.approve(adminId, remarks);
        TestDrive saved = testDriveRepository.save(testDrive);

        String carName = testDrive.getCar().getMake() + " " + testDrive.getCar().getModel();
        notificationService.sendNotification(
                testDrive.getUser(),
                "Test Drive Approved",
                "Your test drive for " + carName + " on " + testDrive.getAppointmentDate() + " at " + testDrive.getAppointmentTime() + " has been approved!",
                "/users/myTestDrive"
        );

        return saved;
    }

    public TestDrive rejectTestDrive(Long id, Long adminId, String remarks) {
        TestDrive testDrive = testDriveRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Test drive not found with id: " + id));

        if (!testDrive.isPending()) {
            throw new RuntimeException("Only pending test drives can be rejected");
        }

        testDrive.reject(adminId, remarks);
        TestDrive saved = testDriveRepository.save(testDrive);

        String carName = testDrive.getCar().getMake() + " " + testDrive.getCar().getModel();
        notificationService.sendNotification(
                testDrive.getUser(),
                "Test Drive Rejected",
                "Your test drive request for " + carName + " on " + testDrive.getAppointmentDate() + " was rejected.",
                "/users/myTestDrive"
        );

        return saved;
    }

    public TestDrive cancelTestDrive(Long id, Long userId) {
        TestDrive testDrive = testDriveRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Test drive not found with id: " + id));

        if (!testDrive.getUser().getId().equals(userId)) {
            throw new RuntimeException("You can only cancel your own test drives");
        }
        if (testDrive.isRejected()) {
            throw new RuntimeException("Cannot cancel rejected test drives");
        }

        testDrive.cancel();
        return testDriveRepository.save(testDrive);
    }

    public TestDrive completeTestDrive(Long id) {
        TestDrive testDrive = testDriveRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Test drive not found with id: " + id));

        if (!testDrive.isApproved()) {
            throw new RuntimeException("Only approved test drives can be marked as completed");
        }

        testDrive.complete();
        return testDriveRepository.save(testDrive);
    }

    public TestDrive updateTestDrive(Long id, TestDrive updatedTestDrive) {
        TestDrive testDrive = testDriveRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Test drive not found with id: " + id));

        if (!testDrive.isPending()) {
            throw new RuntimeException("Cannot update non-pending test drives");
        }
        if (updatedTestDrive.getAppointmentDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Appointment date cannot be in the past");
        }

        boolean conflict = testDriveRepository.existsTimeConflict(
                testDrive.getCar(),
                updatedTestDrive.getAppointmentDate(),
                updatedTestDrive.getAppointmentTime(),
                id
        );
        if (conflict) {
            throw new IllegalStateException("This time slot is already booked by another user. Please select a different time.");
        }

        testDrive.setAppointmentDate(updatedTestDrive.getAppointmentDate());
        testDrive.setAppointmentTime(updatedTestDrive.getAppointmentTime());
        testDrive.setNotes(updatedTestDrive.getNotes());

        return testDriveRepository.save(testDrive);
    }

    public void deleteTestDrive(Long id) {
        if (!testDriveRepository.existsById(id)) {
            throw new RuntimeException("Test drive not found with id: " + id);
        }
        testDriveRepository.deleteById(id);
    }

    public long getPendingTestDriveCount() { return testDriveRepository.countByStatus("PENDING"); }
    public long getTestDriveCountForUser(User user) { return testDriveRepository.countByUser(user); }
    public long getTestDriveCountForCar(Car car) { return testDriveRepository.countByCar(car); }
}