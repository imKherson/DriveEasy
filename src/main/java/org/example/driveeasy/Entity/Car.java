package org.example.driveeasy.Entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "cars")
public class Car {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "seller_id", nullable = false)
    private User seller;

    @Column(name = "make", nullable = false, length = 50)
    @NotBlank(message = "Make is required")
    private String make;

    @Column(name = "model", nullable = false, length = 50)
    @NotBlank(message = "Model is required")
    private String model;

    @Column(name = "registration_year", nullable = false)
    @Min(value = 1900, message = "Year must be 1900 or later")
    @Max(value = 2026, message = "Year cannot be in the future")
    @NotNull(message = "Registration year is required")
    private Integer registrationYear;

    @Column(name = "price", nullable = false, precision = 10, scale = 2)
    @NotNull(message = "Price is required")
    @DecimalMin(value = "0.01", message = "Price must be greater than 0")
    private BigDecimal price;

    @OneToMany(mappedBy = "car", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("id ASC")
    private java.util.List<CarImage> images = new java.util.ArrayList<>();

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Column(name = "status", nullable = false, length = 20)
    private String status;

    @Column(name = "description", length = 1000)
    private String description;

    @Column(name = "mileage")
    private Integer mileage;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public Car() {
    }

    public java.util.List<CarImage> getImages() {
        return images;
    }

    public void setImages(java.util.List<CarImage> images) {
        this.images = images;
    }

    public void addImage(String url) {
        if (url != null && !url.isBlank()) {
            this.images.add(new CarImage(url, this));
            if (this.imageUrl == null || this.imageUrl.isBlank()) {
                this.imageUrl = url;
            }
        }
    }

    public java.util.List<String> getAllImageUrls() {
        java.util.List<String> urls = new java.util.ArrayList<>();
        if (this.images != null && !this.images.isEmpty()) {
            for (CarImage img : this.images) {
                urls.add(img.getImageUrl());
            }
        } else if (this.imageUrl != null && !this.imageUrl.isBlank()) {
            urls.add(this.imageUrl);
        }
        return urls;
    }

    public Car(String make, String model, Integer registrationYear, BigDecimal price, User seller) {
        this.make = make;
        this.model = model;
        this.registrationYear = registrationYear;
        this.price = price;
        this.seller = seller;
        this.status = "ACTIVE";
        this.createdAt = LocalDateTime.now();
    }

    public Car(String make, String model, Integer registrationYear, BigDecimal price,
               String imageUrl, String status, String description, Integer mileage, User seller) {
        this.make = make;
        this.model = model;
        this.registrationYear = registrationYear;
        this.price = price;
        this.imageUrl = imageUrl;
        this.status = status;
        this.description = description;
        this.mileage = mileage;
        this.seller = seller;
        this.createdAt = LocalDateTime.now();
    }

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        if (status == null) {
            status = "ACTIVE";
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getMake() {
        return make;
    }

    public void setMake(String make) {
        this.make = make;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public Integer getRegistrationYear() {
        return registrationYear;
    }

    public void setRegistrationYear(Integer registrationYear) {
        this.registrationYear = registrationYear;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getMileage() {
        return mileage;
    }

    public void setMileage(Integer mileage) {
        this.mileage = mileage;
    }

    public User getSeller() {
        return seller;
    }

    public void setSeller(User seller) {
        this.seller = seller;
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

    public boolean isActive() {
        return "ACTIVE".equals(status);
    }

    public void activate() {
        this.status = "ACTIVE";
    }

    public void deactivate() {
        this.status = "INACTIVE";
    }

    @Override
    public String toString() {
        return "Car{" +
                "id=" + id +
                ", make='" + make + '\'' +
                ", model='" + model + '\'' +
                ", registrationYear=" + registrationYear +
                ", price=" + price +
                ", status='" + status + '\'' +
                '}';
    }
}
