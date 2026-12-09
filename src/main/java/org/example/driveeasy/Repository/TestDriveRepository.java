package org.example.driveeasy.Repository;

import org.example.driveeasy.Entity.Car;
import org.example.driveeasy.Entity.TestDrive;
import org.example.driveeasy.Entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Repository
public interface TestDriveRepository extends JpaRepository<TestDrive, Long> {

    List<TestDrive> findByUserOrderByAppointmentDateDesc(User user);
    List<TestDrive> findByCarOrderByAppointmentDateDesc(Car car);
    List<TestDrive> findByStatusOrderByCreatedAtDesc(String status);
    List<TestDrive> findByStatus(String status);
    List<TestDrive> findByCarAndStatus(Car car, String status);
    List<TestDrive> findByCreatedAtAfter(java.time.LocalDateTime startDateTime);
    List<TestDrive> findByUserAndAppointmentDateGreaterThanEqualOrderByAppointmentDateAsc(User user, LocalDate currentDate);

    @Query("SELECT COUNT(t) > 0 FROM TestDrive t WHERE t.car = :car " +
            "AND t.appointmentDate = :date AND t.appointmentTime = :time " +
            "AND t.status IN ('PENDING', 'APPROVED') " +
            "AND (:excludeId IS NULL OR t.id <> :excludeId)")
    boolean existsTimeConflict(@Param("car") Car car,
                               @Param("date") LocalDate date,
                               @Param("time") LocalTime time,
                               @Param("excludeId") Long excludeId);

    @Query("SELECT t.appointmentTime FROM TestDrive t WHERE t.car = :car " +
            "AND t.appointmentDate = :date AND t.status IN ('PENDING', 'APPROVED')")
    List<LocalTime> findBookedTimesByCarAndDate(@Param("car") Car car,
                                                @Param("date") LocalDate date);

    long countByStatus(String status);
    long countByUser(User user);
    long countByCar(Car car);
}