package org.example.driveeasy.Controller;

import org.example.driveeasy.Config.CusDetailsServ;
import org.example.driveeasy.Entity.*;
import org.example.driveeasy.Service.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final UserService userService;
    private final CarService carService;
    private final TestDriveService testDriveService;
    private final BidService bidService;
    private final CusDetailsServ userDetailsService;
    private final org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    @Autowired
    public AdminController(UserService userService,
                           CarService carService,
                           TestDriveService testDriveService,
                           BidService bidService,
                           CusDetailsServ userDetailsService,
                           org.springframework.security.crypto.password.PasswordEncoder passwordEncoder) {
        this.userService = userService;
        this.carService = carService;
        this.testDriveService = testDriveService;
        this.bidService = bidService;
        this.userDetailsService = userDetailsService;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/dashboard")
    public String adminDashboard(Model model) {
        long totalUsers = userService.getTotalUserCount();
        long totalAdmins = userService.getAdminCount();
        long totalCars = carService.getTotalCarCount();
        long activeCars = carService.getActiveCarCount();
        long pendingTestDrives = testDriveService.getPendingTestDriveCount();
        long pendingBids = bidService.getPendingBidCount();

        model.addAttribute("totalUsers", totalUsers);
        model.addAttribute("totalAdmins", totalAdmins);
        model.addAttribute("totalCars", totalCars);
        model.addAttribute("activeCars", activeCars);
        model.addAttribute("pendingTestDrives", pendingTestDrives);
        model.addAttribute("pendingBids", pendingBids);

        // 1. 图表一：各品牌在售车辆分布
        java.util.Map<String, Long> brandDistribution = carService.getActiveCarCountByMake();
        model.addAttribute("brandLabels", new java.util.ArrayList<>(brandDistribution.keySet()));
        model.addAttribute("brandCounts", new java.util.ArrayList<>(brandDistribution.values()));

        // 2. 图表二：近 7 天出价与试驾预约趋势
        java.time.LocalDate today = java.time.LocalDate.now();
        java.time.LocalDate startDate = today.minusDays(6);
        java.time.LocalDateTime startDateTime = startDate.atStartOfDay();
        java.time.format.DateTimeFormatter labelFormatter = java.time.format.DateTimeFormatter.ofPattern("dd MMM");

        java.util.List<String> trendLabels = new java.util.ArrayList<>();
        java.util.Map<java.time.LocalDate, Long> bidCountMap = new java.util.LinkedHashMap<>();
        java.util.Map<java.time.LocalDate, Long> tdCountMap = new java.util.LinkedHashMap<>();

        for (int i = 0; i < 7; i++) {
            java.time.LocalDate d = startDate.plusDays(i);
            trendLabels.add(d.format(labelFormatter));
            bidCountMap.put(d, 0L);
            tdCountMap.put(d, 0L);
        }

        for (Bid b : bidService.getAllBids()) {
            if (b.getCreatedAt() != null && !b.getCreatedAt().isBefore(startDateTime)) {
                java.time.LocalDate d = b.getCreatedAt().toLocalDate();
                if (bidCountMap.containsKey(d)) {
                    bidCountMap.put(d, bidCountMap.get(d) + 1);
                }
            }
        }

        for (TestDrive td : testDriveService.getAllTestDrives()) {
            if (td.getCreatedAt() != null && !td.getCreatedAt().isBefore(startDateTime)) {
                java.time.LocalDate d = td.getCreatedAt().toLocalDate();
                if (tdCountMap.containsKey(d)) {
                    tdCountMap.put(d, tdCountMap.get(d) + 1);
                }
            }
        }

        model.addAttribute("trendLabels", trendLabels);
        model.addAttribute("bidTrendData", new java.util.ArrayList<>(bidCountMap.values()));
        model.addAttribute("testDriveTrendData", new java.util.ArrayList<>(tdCountMap.values()));

        return "admin/dashboard";
    }


    @GetMapping("/userManage")
    public String manageUsers(Model model) {
        List<User> users = userService.getAllUsers();
        model.addAttribute("users", users);
        return "admin/userManage";
    }


    @GetMapping("/search-users")
    public String searchUsers(@RequestParam String searchTerm, Model model) {
        List<User> users = userService.searchUsers(searchTerm);
        model.addAttribute("users", users);
        model.addAttribute("searchTerm", searchTerm);
        return "admin/userManage";
    }


    @GetMapping("/user/{id}")
    public String viewUser(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        Optional<User> userOpt = userService.getUserById(id);

        if (userOpt.isPresent()) {
            User user = userOpt.get();
            long carsPosted = carService.getCarCountBySeller(user);
            long testDrivesBooked = testDriveService.getTestDriveCountForUser(user);
            long bidsSubmitted = bidService.getBidCountByBidder(user);

            model.addAttribute("user", user);
            model.addAttribute("carsPosted", carsPosted);
            model.addAttribute("testDrivesBooked", testDrivesBooked);
            model.addAttribute("bidsSubmitted", bidsSubmitted);

            return "admin/user-details";
        } else {
            redirectAttributes.addFlashAttribute("error", "User not found");
            return "redirect:/admin/userManage";
        }
    }

    @PostMapping("/promote/{id}")
    public String promoteToAdmin(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            userService.promoteToAdmin(id);
            redirectAttributes.addFlashAttribute("message", "User promoted to admin successfully");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error: " + e.getMessage());
        }
        return "redirect:/admin/userManage";
    }


    @PostMapping("/demote/{id}")
    public String demoteToUser(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            userService.demoteToUser(id);
            redirectAttributes.addFlashAttribute("message", "Admin demoted to user successfully");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error: " + e.getMessage());
        }
        return "redirect:/admin/userManage";
    }


    @PostMapping("/activate-user/{id}")
    public String activateUser(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            userService.activateUser(id);
            redirectAttributes.addFlashAttribute("message", "User activated successfully");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error: " + e.getMessage());
        }
        return "redirect:/admin/userManage";
    }


    @PostMapping("/deactivate-user/{id}")
    public String deactivateUser(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            userService.deactivateUser(id);
            redirectAttributes.addFlashAttribute("message", "User deactivated successfully");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error: " + e.getMessage());
        }
        return "redirect:/admin/userManage";
    }


    @GetMapping("/carManage")
    public String manageCars(Model model) {
        List<Car> cars = carService.getAllCars();
        model.addAttribute("cars", cars);
        return "admin/carManage";
    }


    @PostMapping("/activate-car/{id}")
    public String activateCar(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            carService.activateCar(id);
            redirectAttributes.addFlashAttribute("message", "Car activated successfully");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error: " + e.getMessage());
        }
        return "redirect:/admin/carManage";
    }


    @PostMapping("/deactivate-car/{id}")
    public String deactivateCar(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            carService.deactivateCar(id);
            redirectAttributes.addFlashAttribute("message", "Car deactivated successfully");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error: " + e.getMessage());
        }
        return "redirect:/admin/carManage";
    }


    @GetMapping("/testDriveManage")
    public String pendingTestDrives(Model model) {
        List<TestDrive> testDrives = testDriveService.getPendingTestDrives();
        model.addAttribute("testDrives", testDrives);
        return "admin/testDriveManage";
    }


    @PostMapping("/approve-testDrive/{id}")
    public String approveTestDrive(@PathVariable Long id,
                                   @RequestParam(required = false) String remarks,
                                   Authentication authentication,
                                   RedirectAttributes redirectAttributes) {
        try {
            User admin = userService.getUserByUsername(authentication.getName()).orElseThrow();
            testDriveService.approveTestDrive(id, admin.getId(), remarks);
            redirectAttributes.addFlashAttribute("message", "Test drive approved successfully");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error: " + e.getMessage());
        }
        return "redirect:/admin/testDriveManage";
    }

    @PostMapping("/reject-testDrive/{id}")
    public String rejectTestDrive(@PathVariable Long id,
                                  @RequestParam(required = false) String remarks,
                                  Authentication authentication,
                                  RedirectAttributes redirectAttributes) {
        try {
            User admin = userService.getUserByUsername(authentication.getName()).orElseThrow();
            testDriveService.rejectTestDrive(id, admin.getId(), remarks);
            redirectAttributes.addFlashAttribute("message", "Test drive rejected");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error: " + e.getMessage());
        }
        return "redirect:/admin/testDriveManage";
    }

    @PostMapping("/complete-testDrive/{id}")
    public String completeTestDrive(@PathVariable Long id,
                                    RedirectAttributes redirectAttributes) {
        try {
            testDriveService.completeTestDrive(id);
            redirectAttributes.addFlashAttribute("message", "Test drive marked as completed");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error: " + e.getMessage());
        }
        return "redirect:/admin/all-testDrive";
    }


    @GetMapping("/all-testDrive")
    public String allTestDrives(Model model) {
        List<TestDrive> testDrives = testDriveService.getAllTestDrives();
        model.addAttribute("testDrives", testDrives);
        return "admin/all-testDriveManage";
    }


    @GetMapping("/bidManage")
    public String showAllBids(Model model, Authentication authentication) {
        String username = authentication.getName();
        User user = userDetailsService.getUserByUsername(username);

        if (!user.isAdmin()) {
            return "redirect:/";
        }

        List<Bid> allBids = bidService.getAllBids();

        long pendingCount = bidService.getPendingBidCount();
        long acceptedCount = allBids.stream().filter(Bid::isAccepted).count();
        long rejectedCount = allBids.stream().filter(Bid::isRejected).count();

        model.addAttribute("bids", allBids);
        model.addAttribute("pendingCount", pendingCount);
        model.addAttribute("acceptedCount", acceptedCount);
        model.addAttribute("rejectedCount", rejectedCount);

        return "admin/bidManage";
    }

    @PostMapping("/approve-bid/{id}")
    public String approveBid(@PathVariable Long id,
                             @RequestParam(required = false) String response,
                             RedirectAttributes redirectAttributes) {
        try {
            bidService.acceptBid(id, response);
            redirectAttributes.addFlashAttribute("message", "Bid approved successfully");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error: " + e.getMessage());
        }
        return "redirect:/admin/bidManage";
    }


    @PostMapping("/reject-bid/{id}")
    public String rejectBid(@PathVariable Long id,
                            @RequestParam(required = false) String response,
                            RedirectAttributes redirectAttributes) {
        try {
            bidService.rejectBid(id, response);
            redirectAttributes.addFlashAttribute("message", "Bid rejected successfully");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error: " + e.getMessage());
        }
        return "redirect:/admin/bidManage";
    }

    @GetMapping("/profile")
    public String adminProfile(org.springframework.security.core.Authentication authentication, Model model) {
        User adminUser = userService.getUserByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("Admin user not found"));
        model.addAttribute("user", adminUser);
        return "admin/adminProfile";
    }

    @PostMapping("/profile/update")
    public String updateAdminProfile(@RequestParam String email,
                                     @RequestParam(required = false) String phoneNumber,
                                     @RequestParam(required = false) String address,
                                     org.springframework.security.core.Authentication authentication,
                                     RedirectAttributes redirectAttributes) {
        try {
            User adminUser = userService.getUserByUsername(authentication.getName())
                    .orElseThrow(() -> new RuntimeException("Admin user not found"));
            adminUser.setEmail(email);
            adminUser.setPhoneNumber(phoneNumber);
            adminUser.setAddress(address);
            userService.updateUser(adminUser.getId(), adminUser);

            redirectAttributes.addFlashAttribute("message", "Admin profile updated successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to update profile: " + e.getMessage());
        }
        return "redirect:/admin/profile";
    }

    @PostMapping("/profile/change-password")
    public String changeAdminPassword(@RequestParam String currentPassword,
                                      @RequestParam String newPassword,
                                      @RequestParam String confirmPassword,
                                      Authentication authentication,
                                      RedirectAttributes redirectAttributes) {
        try {
            User adminUser = userService.getUserByUsername(authentication.getName())
                    .orElseThrow(() -> new RuntimeException("Admin user not found"));

            if (!passwordEncoder.matches(currentPassword, adminUser.getPassword())) {
                redirectAttributes.addFlashAttribute("error", "Current password is incorrect.");
                return "redirect:/admin/profile";
            }
            if (newPassword == null || newPassword.length() < 6) {
                redirectAttributes.addFlashAttribute("error", "New password must be at least 6 characters.");
                return "redirect:/admin/profile";
            }
            if (!newPassword.equals(confirmPassword)) {
                redirectAttributes.addFlashAttribute("error", "New password and confirm password do not match.");
                return "redirect:/admin/profile";
            }

            adminUser.setPassword(passwordEncoder.encode(newPassword));
            userService.updateUser(adminUser.getId(), adminUser);

            redirectAttributes.addFlashAttribute("message", "Password changed successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error changing password: " + e.getMessage());
        }
        return "redirect:/admin/profile";
    }
}
