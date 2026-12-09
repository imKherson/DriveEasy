package org.example.driveeasy.Config;

import org.example.driveeasy.Entity.Bid;
import org.example.driveeasy.Entity.Car;
import org.example.driveeasy.Entity.TestDrive;
import org.example.driveeasy.Entity.User;
import org.example.driveeasy.Repository.BidRepository;
import org.example.driveeasy.Repository.CarRepository;
import org.example.driveeasy.Repository.TestDriveRepository;
import org.example.driveeasy.Repository.UserRepository;
import org.example.driveeasy.Service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final CarRepository carRepository;
    private final BidRepository bidRepository;
    private final TestDriveRepository testDriveRepository;
    private final NotificationService notificationService;
    private final PasswordEncoder passwordEncoder;

    @Autowired
    public DataInitializer(UserRepository userRepository,
                           CarRepository carRepository,
                           BidRepository bidRepository,
                           TestDriveRepository testDriveRepository,
                           NotificationService notificationService,
                           PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.carRepository = carRepository;
        this.bidRepository = bidRepository;
        this.testDriveRepository = testDriveRepository;
        this.notificationService = notificationService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) throws Exception {

        // 1. 初始化默认管理员账号
        User admin = userRepository.findByUsername("admin").orElseGet(() -> {
            User u = new User();
            u.setUsername("admin");
            u.setEmail("admin@driveeasy.com");
            u.setPassword(passwordEncoder.encode("admin123"));
            u.setRole("ADMIN");
            u.setIsActive(true);
            u.setPhoneNumber("0123456789");
            u.setAddress("No. 12, Jalan Sutera Tanjung, Taman Sutera Utama, 81300 Skudai, Johor");
            User saved = userRepository.save(u);
            System.out.println("✓ Default Admin User Created (admin / admin123)");
            return saved;
        });

        // 2. 初始化测试卖家账号
        User seller = userRepository.findByUsername("johnSeller").orElseGet(() -> {
            User u = new User();
            u.setUsername("johnSeller");
            u.setEmail("john.seller@driveeasy.com");
            u.setPassword(passwordEncoder.encode("john123"));
            u.setRole("USER");
            u.setIsActive(true);
            u.setPhoneNumber("0112233445");
            u.setAddress("Taman Molek, 81100 Johor Bahru, Johor");
            User saved = userRepository.save(u);
            System.out.println("✓ Sample Seller Created (johnSeller / john123)");
            return saved;
        });

        // 3. 初始化测试买家账号
        User buyer = userRepository.findByUsername("chongBuyer").orElseGet(() -> {
            User u = new User();
            u.setUsername("chongBuyer");
            u.setEmail("chong.buyer@driveeasy.com");
            u.setPassword(passwordEncoder.encode("user123"));
            u.setRole("USER");
            u.setIsActive(true);
            u.setPhoneNumber("0198877665");
            u.setAddress("Bukit Indah, 79100 Iskandar Puteri, Johor");
            User saved = userRepository.save(u);
            System.out.println("✓ Sample Buyer Created (chongBuyer / user123)");
            return saved;
        });

        // 4. 若当前数据库无车辆数据，自动初始化 6 辆多图在售车及模拟出价/试驾记录
        if (carRepository.count() == 0) {
            Car car1 = createSampleCar(
                    "BMW", "330i M Sport", 2023, 24500, new BigDecimal("198000.00"),
                    "Full service record with Auto Bavaria. Accident-free, original M Sport package, Harman Kardon sound system, and valid warranty.",
                    seller,
                    "https://cdn.gianhangvn.com/image/bmw-330i-g20-lci-2023-lap-rap-3-23crtyy.jpg",
                    "https://delightgarage.com.au/wp-content/uploads/2024/07/IMG_8546-scaled.jpg"
            );

            Car car2 = createSampleCar(
                    "Toyota", "Camry 2.5V", 2022, 38000, new BigDecimal("138500.00"),
                    "One careful executive owner in Johor Bahru. Full Toyota service history, leather seats, 360-degree camera, tip-top condition.",
                    seller,
                    "https://www.dispatch.com/gcdn/authoring/images/MotorTrend/2024/06/28/USAT/74243566007-001-2025-toyota-camry-se-front-quarter-static.jpeg?crop=1919,1079,x0,y0&width=1919&height=1079&format=pjpg&auto=webp",
                    "https://cdn.dealrimages.com/JO/R9/3N/SO7I6MMUHH1Q9W.jpg?h=1200"
            );

            Car car3 = createSampleCar(
                    "Honda", "Civic 1.5 RS", 2024, 14200, new BigDecimal("126800.00"),
                    "Like-new condition with Honda Sensing suite, Bose audio, wireless Apple CarPlay, and tinted windows.",
                    seller,
                    "https://static0.hotcarsimages.com/wordpress/wp-content/uploads/wm/2024/01/civic-type-r-48.jpg?w=1600&h=900&fit=crop",
                    "https://bringatrailer.com/wp-content/uploads/2026/01/2023_honda_civic-type-r_2023_honda_civic-type-r_p1369833-03836-scaled-ksh7mr_4a4f08-67044.jpg?w=940"
            );

            Car car4 = createSampleCar(
                    "Mercedes-AMG", "CLA 45 S 4MATIC+", 2022, 21000, new BigDecimal("318000.00"),
                    "Handcrafted 2.0L M139 turbocharged engine (421 hp), AMG Performance seats, Burmester surround sound, full service record.",
                    seller,
                    "https://img-ik.cars.co.za/ik-seo/carsimages/11017520/2021-Mercedes-AMG-CLA-45-S-AMG.jpg?v=2972799244&tr=f-auto,h-800,w-1200,q-85",
                    "https://img-ik.cars.co.za/ik-seo/carsimages/tr:n-vehicle_gallery:f-auto/10959706_5/2022-Mercedes-AMG-CLA-45-S-AMG.jpg?v=3373598868"
            );


            // 5. 创建模拟出价（让 BMW 330i 成为高热度热门车，并填充后台趋势图）
            Bid bid1 = new Bid(car1, buyer, new BigDecimal("190000.00"));
            bidRepository.save(bid1);

            Bid bid2 = new Bid(car1, admin, new BigDecimal("193500.00"));
            bidRepository.save(bid2);

            Bid bid3 = new Bid(car3, buyer, new BigDecimal("122000.00"));
            bidRepository.save(bid3);

            // 6. 创建模拟试驾预约
            TestDrive td1 = new TestDrive();
            td1.setCar(car1);
            td1.setUser(buyer);
            td1.setAppointmentDate(LocalDate.now().plusDays(2));
            td1.setAppointmentTime(LocalTime.of(10, 0));
            td1.setNotes("Would like to inspect engine bay and test on highway.");
            td1.setStatus("PENDING");
            testDriveRepository.save(td1);

            TestDrive td2 = new TestDrive();
            td2.setCar(car2);
            td2.setUser(buyer);
            td2.setAppointmentDate(LocalDate.now().plusDays(3));
            td2.setAppointmentTime(LocalTime.of(14, 0));
            td2.setNotes("Viewing with family.");
            td2.setStatus("PENDING");
            td2.approve(admin.getId(), "Confirmed at Skudai showroom.");
            testDriveRepository.save(td2);

            // 7. 发送初始通知供演示铃铛效果
            notificationService.sendNotification(
                    seller,
                    "New Bid Received",
                    "chong_buyer offered RM 190000.00 for your BMW 330i M Sport.",
                    "/users/receiveBid"
            );
            notificationService.sendNotification(
                    admin,
                    "Pending Test Drive Approval",
                    "chong_buyer booked a test drive for BMW 330i M Sport.",
                    "/admin/testDriveManage"
            );

            System.out.println("✓ Sample Data Initialized: 6 Multi-Image Cars, Bids & Test Drives Ready!");
        }
    }

    private Car createSampleCar(String make, String model, int year, int mileage,
                                BigDecimal price, String description, User seller,
                                String... imageUrls) {
        Car car = new Car();
        car.setMake(make);
        car.setModel(model);
        car.setRegistrationYear(year);
        car.setMileage(mileage);
        car.setPrice(price);
        car.setDescription(description);
        car.setSeller(seller);
        car.setStatus("ACTIVE");

        for (String url : imageUrls) {
            car.addImage(url);
        }
        return carRepository.save(car);
    }
}
