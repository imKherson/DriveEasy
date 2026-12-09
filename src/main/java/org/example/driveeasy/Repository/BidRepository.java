package org.example.driveeasy.Repository;

import org.example.driveeasy.Entity.Bid;
import org.example.driveeasy.Entity.Car;
import org.example.driveeasy.Entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface BidRepository extends JpaRepository<Bid, Long> {

    List<Bid> findByCarOrderByBidAmountDesc(Car car);
    List<Bid> findByBidderOrderByCreatedAtDesc(User bidder);
    List<Bid> findByStatusOrderByCreatedAtDesc(String status);
    List<Bid> findByCarAndStatus(Car car, String status);
    List<Bid> findByCreatedAtAfter(java.time.LocalDateTime startDateTime);
    boolean existsByCarAndBidderAndStatus(Car car, User bidder, String status);

    @Query("SELECT b FROM Bid b WHERE b.car = :car ORDER BY b.bidAmount DESC LIMIT 1")
    Optional<Bid> findHighestBidForCar(Car car);

    long countByCar(Car car);
    long countByBidder(User bidder);
    long countByStatus(String status);

    @Query("SELECT b FROM Bid b WHERE b.car.seller = :seller ORDER BY b.createdAt DESC")
    List<Bid> findBidsForSellerCars(User seller);

    @Query("SELECT b FROM Bid b WHERE b.car.seller = :seller AND b.status = 'PENDING' ORDER BY b.createdAt DESC")
    List<Bid> findPendingBidsForSeller(User seller);

    @Query("SELECT AVG(b.bidAmount) FROM Bid b WHERE b.car = :car")
    BigDecimal getAverageBidForCar(Car car);
}
