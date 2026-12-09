package org.example.driveeasy.Repository;

import org.example.driveeasy.Entity.Car;
import org.example.driveeasy.Entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.math.BigDecimal;
import java.util.List;

@Repository
public interface CarRepository extends JpaRepository<Car, Long> {

    List<Car> findByStatusOrderByCreatedAtDesc(String status);
    List<Car> findBySeller(User seller);
    List<Car> findBySellerAndStatus(User seller, String status);
    List<Car> findByMakeContainingIgnoreCase(String make);
    List<Car> findByModelContainingIgnoreCase(String model);
    List<Car> findByRegistrationYear(Integer year);
    List<Car> findByPriceBetween(BigDecimal minPrice, BigDecimal maxPrice);

    @Query("SELECT c FROM Car c WHERE " +
            "(:make IS NULL OR LOWER(c.make) LIKE LOWER(CONCAT('%', :make, '%'))) AND " +
            "(:model IS NULL OR LOWER(c.model) LIKE LOWER(CONCAT('%', :model, '%'))) AND " +
            "(:minYear IS NULL OR c.registrationYear >= :minYear) AND " +
            "(:maxYear IS NULL OR c.registrationYear <= :maxYear) AND " +
            "(:minPrice IS NULL OR c.price >= :minPrice) AND " +
            "(:maxPrice IS NULL OR c.price <= :maxPrice) AND " +
            "c.status = :status " +
            "ORDER BY c.createdAt DESC")
    List<Car> searchCars(@Param("make") String make,
                         @Param("model") String model,
                         @Param("minYear") Integer minYear,
                         @Param("maxYear") Integer maxYear,
                         @Param("minPrice") BigDecimal minPrice,
                         @Param("maxPrice") BigDecimal maxPrice,
                         @Param("status") String status);

    long countByStatus(String status);
    long countBySeller(User seller);

    @Query("SELECT UPPER(TRIM(c.make)), COUNT(c) FROM Car c WHERE c.status = 'ACTIVE' GROUP BY UPPER(TRIM(c.make)) ORDER BY COUNT(c) DESC")
    List<Object[]> countActiveCarsByMake();
    @Query("SELECT c FROM Car c LEFT JOIN Bid b ON b.car = c WHERE c.status = 'ACTIVE' GROUP BY c ORDER BY COUNT(b) DESC, c.createdAt DESC")
    List<Car> findPopularActiveCars();
}
