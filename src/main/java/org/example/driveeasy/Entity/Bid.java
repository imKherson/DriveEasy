package org.example.driveeasy.Entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "bid")
public class Bid {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "car_id", nullable = false)
    private Car car;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bidder_id", nullable = false)
    private User bidder;

    @Column(name = "bid_amount", nullable = false, precision = 10, scale = 2)
    @NotNull(message = "Bid amount is required")
    @DecimalMin(value = "0.01", message = "Bid amount must be greater than 0")
    private BigDecimal bidAmount;

    @Column(name = "status", nullable = false, length = 20)
    private String status;

    @Column(name = "seller_response", length = 500)
    private String sellerResponse;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "responded_at")
    private LocalDateTime respondedAt;

    public Bid() {
    }

    public Bid(Car car, User bidder, BigDecimal bidAmount) {
        this.car = car;
        this.bidder = bidder;
        this.bidAmount = bidAmount;
        this.status = "PENDING";
        this.createdAt = LocalDateTime.now();
    }

    public Bid(Car car, User bidder, BigDecimal bidAmount, String message) {
        this.car = car;
        this.bidder = bidder;
        this.bidAmount = bidAmount;
        this.status = "PENDING";
        this.createdAt = LocalDateTime.now();
    }

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        if (status == null) {
            status = "PENDING";
        }
    }
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    // getter and setter
    public Long getId() {
        return id;
    }
    public void setId(Long id) {
        this.id = id;
    }

    public Car getCar() {
        return car;
    }
    public void setCar(Car car) {
        this.car = car;
    }

    public User getBidder() {
        return bidder;
    }
    public void setBidder(User bidder) {
        this.bidder = bidder;
    }

    public BigDecimal getBidAmount() {
        return bidAmount;
    }
    public void setBidAmount(BigDecimal bidAmount) {
        this.bidAmount = bidAmount;
    }

    public String getStatus() {
        return status;
    }
    public void setStatus(String status) {
        this.status = status;
    }

    public String getSellerResponse() {
        return sellerResponse;
    }
    public void setSellerResponse(String sellerResponse) {
        this.sellerResponse = sellerResponse;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public LocalDateTime getRespondedAt() {
        return respondedAt;
    }
    public void setRespondedAt(LocalDateTime respondedAt) {
        this.respondedAt = respondedAt;
    }


    public boolean isPending() {
        return "PENDING".equals(status);
    }
    public boolean isAccepted() {
        return "ACCEPTED".equals(status);
    }
    public boolean isRejected() {
        return "REJECTED".equals(status);
    }
    public boolean isWithdrawn() {
        return "WITHDRAWN".equals(status);
    }

    public void accept(String response) {
        this.status = "ACCEPTED";
        this.sellerResponse = response;
        this.respondedAt = LocalDateTime.now();
    }

    public void reject(String response) {
        this.status = "REJECTED";
        this.sellerResponse = response;
        this.respondedAt = LocalDateTime.now();
    }

    public void withdraw() {
        this.status = "WITHDRAWN";
    }

    @Override
    public String toString() {
        return "Bid{" +
                "id=" + id +
                ", carId=" + (car != null ? car.getId() : "null") +
                ", bidderId=" + (bidder != null ? bidder.getId() : "null") +
                ", bidAmount=" + bidAmount +
                ", status='" + status + '\'' +
                ", createdAt=" + createdAt +
                '}';
    }
}
