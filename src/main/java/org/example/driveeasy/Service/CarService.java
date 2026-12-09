package org.example.driveeasy.Service;

import org.example.driveeasy.Entity.Car;
import org.example.driveeasy.Entity.User;
import org.example.driveeasy.Repository.CarRepository;
import org.example.driveeasy.Util.FileUpload;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class CarService {

    private final CarRepository carRepository;

    @Autowired
    public CarService(CarRepository carRepository) {
        this.carRepository = carRepository;
    }

    public Car addCar(Car car) {
        if (car.getMake() == null || car.getMake().trim().isEmpty()) {
            throw new IllegalArgumentException("Car make cannot be empty");
        }
        if (car.getModel() == null || car.getModel().trim().isEmpty()) {
            throw new IllegalArgumentException("Car model cannot be empty");
        }
        if (car.getPrice() == null || car.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Car price must be greater than 0");
        }
        if (car.getStatus() == null || car.getStatus().isEmpty()) {
            car.setStatus("ACTIVE");
        }
        return carRepository.save(car);
    }

    public Optional<Car> getCarById(Long id) {
        return carRepository.findById(id);
    }

    public List<Car> getAllCars() {
        return carRepository.findAll();
    }

    public List<Car> getActiveCars() {
        return carRepository.findByStatusOrderByCreatedAtDesc("ACTIVE");
    }

    public List<Car> getCarsBySeller(User seller) {
        return carRepository.findBySeller(seller);
    }

    public List<Car> findActiveCarsBySeller(User seller) {
        return carRepository.findBySellerAndStatus(seller, "ACTIVE");
    }

    public Car updatedCar(Long id, Car updatedCar) {
        Car car = carRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Car not found with id: " + id));

        car.setMake(updatedCar.getMake());
        car.setModel(updatedCar.getModel());
        car.setRegistrationYear(updatedCar.getRegistrationYear());
        car.setPrice(updatedCar.getPrice());
        car.setDescription(updatedCar.getDescription());
        car.setMileage(updatedCar.getMileage());

        if (updatedCar.getImageUrl() != null) {
            car.setImageUrl(updatedCar.getImageUrl());
        }
        return carRepository.save(car);
    }

    public Car activateCar(Long id) {
        Car car = carRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Car not found with id: " + id));
        car.activate();
        return carRepository.save(car);
    }

    public Car deactivateCar(Long id) {
        Car car = carRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Car not found with id: " + id));
        car.deactivate();
        return carRepository.save(car);
    }

    public void deleteCar(Long id) {
        if (!carRepository.existsById(id)) {
            throw new RuntimeException("Car not found with id: " + id);
        }
        carRepository.deleteById(id);
    }

    public List<Car> searchCars(String make, String model, Integer minYear, Integer maxYear,
                                BigDecimal minPrice, BigDecimal maxPrice) {
        String cleanMake = (make != null && !make.trim().isEmpty()) ? make.trim() : null;
        String cleanModel = (model != null && !model.trim().isEmpty()) ? model.trim() : null;
        return carRepository.searchCars(cleanMake, cleanModel, minYear, maxYear, minPrice, maxPrice, "ACTIVE");
    }

    public List<Car> findCarsByMake(String make) {
        return carRepository.findByMakeContainingIgnoreCase(make);
    }

    public List<Car> findCarsByModel(String model) {
        return carRepository.findByModelContainingIgnoreCase(model);
    }

    public List<Car> findCarsByYear(Integer year) {
        return carRepository.findByRegistrationYear(year);
    }

    public List<Car> findCarsByPriceRange(BigDecimal minPrice, BigDecimal maxPrice) {
        return carRepository.findByPriceBetween(minPrice, maxPrice);
    }

    public long getTotalCarCount() {
        return carRepository.count();
    }

    public long getActiveCarCount() {
        return carRepository.countByStatus("ACTIVE");
    }

    public long getCarCountBySeller(User seller) {
        return carRepository.countBySeller(seller);
    }

    public boolean isCarOwnedByUser(Long carId, Long userId) {
        Optional<Car> carOpt = carRepository.findById(carId);
        return carOpt.isPresent() && carOpt.get().getSeller().getId().equals(userId);
    }

    public java.util.Map<String, Long> getActiveCarCountByMake() {
        java.util.Map<String, Long> result = new java.util.LinkedHashMap<>();
        List<Object[]> rows = carRepository.countActiveCarsByMake();
        for (Object[] row : rows) {
            String make = (String) row[0];
            Long count = (Long) row[1];
            result.put(make, count);
        }
        return result;
    }

    public Optional<Car> getLatestActiveCar() {
        List<Car> activeCars = carRepository.findByStatusOrderByCreatedAtDesc("ACTIVE");
        return activeCars.isEmpty() ? Optional.empty() : Optional.of(activeCars.get(0));
    }

    public Optional<Car> getPopularActiveCar() {
        List<Car> popularCars = carRepository.findPopularActiveCars();
        if (popularCars.isEmpty()) {
            return Optional.empty();
        }
        // 如果第一辆和“最新发布”是同一辆且还有第二辆在售车，优先展示第二辆避免轮播重复
        Optional<Car> latest = getLatestActiveCar();
        if (latest.isPresent() && popularCars.size() > 1
                && popularCars.get(0).getId().equals(latest.get().getId())) {
            return Optional.of(popularCars.get(1));
        }
        return Optional.of(popularCars.get(0));
    }

    public Car saveCarWithImages(Car car, String uploadDir, org.springframework.web.multipart.MultipartFile[] imageFiles) throws java.io.IOException {
        if (imageFiles != null) {
            int count = 0;
            for (org.springframework.web.multipart.MultipartFile file : imageFiles) {
                if (file != null && !file.isEmpty() && count < 5) {
                    if (!org.example.driveeasy.Util.FileUpload.isImageFile(file)) {
                        throw new IllegalArgumentException("Please upload valid image files only");
                    }
                    if (!org.example.driveeasy.Util.FileUpload.isValidFileSize(file, 10)) {
                        throw new IllegalArgumentException("Each image size must be less than 10MB");
                    }
                    String fileName = org.example.driveeasy.Util.FileUpload.saveFile(
                            uploadDir, file.getOriginalFilename(), file);
                    car.addImage("/uploads/" + fileName);
                    count++;
                }
            }
        }
        return addCar(car);
    }

    public Car updateCarWithImages(Long id, Car updatedCar, String uploadDir, org.springframework.web.multipart.MultipartFile[] newImageFiles) throws java.io.IOException {
        Car existingCar = carRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Car not found with id: " + id));

        existingCar.setMake(updatedCar.getMake());
        existingCar.setModel(updatedCar.getModel());
        existingCar.setRegistrationYear(updatedCar.getRegistrationYear());
        existingCar.setMileage(updatedCar.getMileage());
        existingCar.setPrice(updatedCar.getPrice());
        existingCar.setDescription(updatedCar.getDescription());

        // 检查是否上传了新的有效图片
        boolean hasNewUpload = false;
        if (newImageFiles != null) {
            for (org.springframework.web.multipart.MultipartFile f : newImageFiles) {
                if (f != null && !f.isEmpty()) {
                    hasNewUpload = true;
                    break;
                }
            }
        }

        if (hasNewUpload) {
            existingCar.getImages().clear();
            existingCar.setImageUrl(null);
            int count = 0;
            for (org.springframework.web.multipart.MultipartFile file : newImageFiles) {
                if (file != null && !file.isEmpty() && count < 5) {
                    if (!org.example.driveeasy.Util.FileUpload.isImageFile(file)) {
                        throw new IllegalArgumentException("Please upload valid image files only");
                    }
                    if (!org.example.driveeasy.Util.FileUpload.isValidFileSize(file, 10)) {
                        throw new IllegalArgumentException("Each image size must be less than 10MB");
                    }
                    String fileName = org.example.driveeasy.Util.FileUpload.saveFile(
                            uploadDir, file.getOriginalFilename(), file);
                    existingCar.addImage("/uploads/" + fileName);
                    count++;
                }
            }
        }

        return carRepository.save(existingCar);
    }
}
