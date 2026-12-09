package org.example.driveeasy.Service;

import org.example.driveeasy.Entity.Bid;
import org.example.driveeasy.Entity.Car;
import org.example.driveeasy.Entity.TestDrive;
import org.example.driveeasy.Entity.User;
import org.example.driveeasy.Repository.BidRepository;
import org.example.driveeasy.Repository.CarRepository;
import org.example.driveeasy.Repository.TestDriveRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class BidService {

    private final BidRepository bidRepository;
    private final CarRepository carRepository;
    private final TestDriveRepository testDriveRepository;
    private final NotificationService notificationService;

    @Autowired
    public BidService(BidRepository bidRepository,
                      CarRepository carRepository,
                      TestDriveRepository testDriveRepository,
                      NotificationService notificationService) {
        this.bidRepository = bidRepository;
        this.carRepository = carRepository;
        this.testDriveRepository = testDriveRepository;
        this.notificationService = notificationService;
    }

    public Bid submitBid(Bid bid) {
        if (bid.getBidAmount() == null || bid.getBidAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Bid amount must be greater than 0");
        }

        Car car = bid.getCar();
        User bidder = bid.getBidder();

        if (!"ACTIVE".equals(car.getStatus())) {
            throw new RuntimeException("This vehicle is no longer available for bidding");
        }

        if (car.getSeller().getId().equals(bidder.getId())) {
            throw new RuntimeException("You cannot bid on your own car");
        }

        if (bidRepository.existsByCarAndBidderAndStatus(car, bidder, "PENDING")) {
            throw new RuntimeException("You already have a pending bid on this car. Please edit your existing bid instead.");
        }

        BigDecimal minAllowedBid = car.getPrice().multiply(new BigDecimal("0.50")).setScale(2, RoundingMode.HALF_UP);
        if (bid.getBidAmount().compareTo(minAllowedBid) < 0) {
            throw new IllegalArgumentException("Bid amount cannot be lower than 50% of the asking price (RM " + minAllowedBid + ")");
        }

        bid.setStatus("PENDING");
        Bid savedBid = bidRepository.save(bid);

        // 通知卖家收到新出价
        String carName = car.getMake() + " " + car.getModel();
        notificationService.sendNotification(
                car.getSeller(),
                "New Bid Received",
                bidder.getUsername() + " offered RM " + bid.getBidAmount() + " for your " + carName + ".",
                "/users/receiveBid"
        );

        return savedBid;
    }

    public Optional<Bid> getBidById(Long id) { return bidRepository.findById(id); }
    public List<Bid> getAllBids() { return bidRepository.findAll(); }
    public List<Bid> getBidsByCar(Car car) { return bidRepository.findByCarOrderByBidAmountDesc(car); }
    public List<Bid> getBidsByBidder(User bidder) { return bidRepository.findByBidderOrderByCreatedAtDesc(bidder); }
    public List<Bid> getBidsForSellerCars(User seller) { return bidRepository.findBidsForSellerCars(seller); }
    public Optional<Bid> getHighestBidForCar(Car car) { return bidRepository.findHighestBidForCar(car); }

    public Bid acceptBid(Long id, String response) {
        Bid bid = bidRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Bid not found with id: " + id));

        if (!bid.isPending()) {
            throw new RuntimeException("Only pending bids can be accepted");
        }

        Car car = bid.getCar();
        if (!"ACTIVE".equals(car.getStatus())) {
            throw new RuntimeException("This vehicle is already sold or inactive");
        }

        bid.accept(response);
        Bid savedBid = bidRepository.save(bid);

        String carName = car.getMake() + " " + car.getModel();
        // 通知中标买家
        notificationService.sendNotification(
                bid.getBidder(),
                "Bid Accepted!",
                "Congratulations! Your bid of RM " + bid.getBidAmount() + " for " + carName + " has been accepted.",
                "/users/myBid"
        );

        car.setStatus("SOLD");
        carRepository.save(car);

        List<Bid> otherPendingBids = bidRepository.findByCarAndStatus(car, "PENDING");
        for (Bid otherBid : otherPendingBids) {
            if (!otherBid.getId().equals(bid.getId())) {
                otherBid.reject("Vehicle has been sold to another buyer.");
                bidRepository.save(otherBid);

                notificationService.sendNotification(
                        otherBid.getBidder(),
                        "Bid Closed - Vehicle Sold",
                        "The " + carName + " you bid on has been sold to another buyer.",
                        "/users/myBid"
                );
            }
        }

        List<TestDrive> pendingTestDrives = testDriveRepository.findByCarAndStatus(car, "PENDING");
        for (TestDrive td : pendingTestDrives) {
            td.cancel();
            td.setAdminRemarks("Cancelled automatically because the vehicle was sold.");
            testDriveRepository.save(td);

            notificationService.sendNotification(
                    td.getUser(),
                    "Test Drive Cancelled",
                    "Your pending test drive for " + carName + " was cancelled because the car has been sold.",
                    "/users/myTestDrive"
            );
        }

        return savedBid;
    }

    public Bid rejectBid(Long id, String response) {
        Bid bid = bidRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Bid not found with id: " + id));

        if (!bid.isPending()) {
            throw new RuntimeException("Only pending bids can be rejected");
        }

        bid.reject(response);
        Bid savedBid = bidRepository.save(bid);

        String carName = bid.getCar().getMake() + " " + bid.getCar().getModel();
        notificationService.sendNotification(
                bid.getBidder(),
                "Bid Rejected",
                "Your bid of RM " + bid.getBidAmount() + " for " + carName + " was not accepted.",
                "/users/myBid"
        );

        return savedBid;
    }

    public Bid withdrawBid(Long id, Long bidderId) {
        Bid bid = bidRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Bid not found with id: " + id));

        if (!bid.getBidder().getId().equals(bidderId)) {
            throw new RuntimeException("You can only withdraw your own bids");
        }
        if (!bid.isPending()) {
            throw new RuntimeException("Only pending bids can be withdrawn");
        }

        bid.withdraw();
        return bidRepository.save(bid);
    }

    public Bid updateBid(Long id, BigDecimal newAmount) {
        Bid bid = bidRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Bid not found with id: " + id));

        if (!bid.isPending()) {
            throw new RuntimeException("Only pending bids can be updated");
        }
        if (newAmount == null || newAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Bid amount must be greater than 0");
        }

        BigDecimal minAllowedBid = bid.getCar().getPrice().multiply(new BigDecimal("0.50")).setScale(2, RoundingMode.HALF_UP);
        if (newAmount.compareTo(minAllowedBid) < 0) {
            throw new IllegalArgumentException("Bid amount cannot be lower than 50% of the asking price (RM " + minAllowedBid + ")");
        }

        bid.setBidAmount(newAmount);
        return bidRepository.save(bid);
    }

    public void deleteBid(Long id) {
        if (!bidRepository.existsById(id)) {
            throw new RuntimeException("Bid not found with id: " + id);
        }
        bidRepository.deleteById(id);
    }

    public long getBidCountByBidder(User bidder) { return bidRepository.countByBidder(bidder); }
    public long getPendingBidCount() { return bidRepository.countByStatus("PENDING"); }

    public boolean canUserBidOnCar(User bidder, Car car) {
        if (car.getSeller().getId().equals(bidder.getId())) {
            return false;
        }
        return "ACTIVE".equals(car.getStatus());
    }
}
