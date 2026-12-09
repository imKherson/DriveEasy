package org.example.driveeasy.Controller;

import org.example.driveeasy.Config.CusDetailsServ;
import org.example.driveeasy.Entity.Bid;
import org.example.driveeasy.Entity.Car;
import org.example.driveeasy.Entity.TestDrive;
import org.example.driveeasy.Entity.User;
import org.example.driveeasy.Service.BidService;
import org.example.driveeasy.Service.CarService;
import org.example.driveeasy.Service.TestDriveService;
import org.example.driveeasy.Service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/users")
public class UserController {

    private final UserService userService;
    private final CarService carService;
    private final TestDriveService testDriveService;
    private final BidService bidService;
    private final CusDetailsServ userDetailsService;

    @Autowired
    public UserController(UserService userService,
                          CarService carService,
                          TestDriveService testDriveService,
                          BidService bidService,
                          CusDetailsServ userDetailsService) {
        this.userService = userService;
        this.carService = carService;
        this.testDriveService = testDriveService;
        this.bidService = bidService;
        this.userDetailsService = userDetailsService;
    }

    @GetMapping("/dashboard")
    public String userDashboard(Authentication authentication, Model model) {
        String username = authentication.getName();
        User user = userDetailsService.getUserByUsername(username);

        long carsPosted = carService.getCarCountBySeller(user);
        long testDrivesBooked = testDriveService.getTestDriveCountForUser(user);
        long bidsSubmitted = bidService.getBidCountByBidder(user);

        model.addAttribute("user", user);
        model.addAttribute("carsPosted", carsPosted);
        model.addAttribute("testDrivesBooked", testDrivesBooked);
        model.addAttribute("bidsSubmitted", bidsSubmitted);

        return "users/dashboard";
    }

    @GetMapping("/profile")
    public String viewProfile(Authentication authentication, Model model) {
        String username = authentication.getName();
        User user = userDetailsService.getUserByUsername(username);
        model.addAttribute("user", user);
        return "users/profile";
    }

    @GetMapping("/editProfile")
    public String showEditProfile(Authentication authentication, Model model) {
        String username = authentication.getName();
        User user = userDetailsService.getUserByUsername(username);
        model.addAttribute("user", user);
        return "users/editProfile";
    }

    @PostMapping("/editProfile")
    public String updateProfile(@ModelAttribute("user") User user,
                                Authentication authentication,
                                RedirectAttributes redirectAttributes) {
        try {
            String username = authentication.getName();
            User currentUser = userDetailsService.getUserByUsername(username);

            userService.updateUser(currentUser.getId(), user);

            redirectAttributes.addFlashAttribute("message", "Profile updated successfully");
            return "redirect:/users/profile";

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error: " + e.getMessage());
            return "redirect:/users/editProfile";
        }
    }

    @GetMapping("/forgotPassword")
    public String showChangePassword() {
        return "users/forgotPassword";
    }

    @PostMapping("/forgotPassword")
    public String changePassword(@RequestParam String oldPassword,
                                 @RequestParam String newPassword,
                                 @RequestParam String confirmPassword,
                                 Authentication authentication,
                                 Model model,
                                 RedirectAttributes redirectAttributes) {

        if (!newPassword.equals(confirmPassword)) {
            model.addAttribute("error", "New passwords do not match");
            return "users/forgotPassword";
        }

        if (newPassword.length() < 6) {
            model.addAttribute("error", "Password must be at least 6 characters");
            return "users/forgotPassword";
        }

        try {
            String username = authentication.getName();
            User user = userDetailsService.getUserByUsername(username);

            userService.changePassword(user.getId(), oldPassword, newPassword);

            redirectAttributes.addFlashAttribute("message", "Password changed successfully");
            return "redirect:/users/profile";

        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
            return "users/forgotPassword";
        }
    }

    @GetMapping("/myCar")
    public String myCars(Authentication authentication, Model model) {
        String username = authentication.getName();
        User user = userDetailsService.getUserByUsername(username);

        List<Car> cars = carService.getCarsBySeller(user);
        model.addAttribute("cars", cars);

        return "users/myCar";
    }

    @GetMapping("/myTestDrive")
    public String myTestDrives(Authentication authentication, Model model) {
        String username = authentication.getName();
        User user = userDetailsService.getUserByUsername(username);

        List<TestDrive> testDrives = testDriveService.getTestDrivesByUser(user);
        model.addAttribute("testDrives", testDrives);

        return "users/myTestDrive";
    }

    @GetMapping("/myBid")
    public String myBids(Authentication authentication, Model model) {
        String username = authentication.getName();
        User user = userDetailsService.getUserByUsername(username);

        List<Bid> bids = bidService.getBidsByBidder(user);
        model.addAttribute("bids", bids);

        return "users/myBid";
    }

    @GetMapping("/receiveBid")
    public String receivedBids(Authentication authentication, Model model) {
        String username = authentication.getName();
        User user = userDetailsService.getUserByUsername(username);

        List<Bid> bids = bidService.getBidsForSellerCars(user);
        model.addAttribute("bids", bids);

        return "users/receiveBid";
    }

    @PostMapping("/bid/accept/{id}")
    public String acceptBid(@PathVariable Long id,
                            @RequestParam(required = false) String response,
                            Authentication authentication,
                            RedirectAttributes redirectAttributes) {
        try {
            String username = authentication.getName();
            User user = userDetailsService.getUserByUsername(username);

            Optional<Bid> bidOpt = bidService.getBidById(id);
            if (bidOpt.isEmpty()) {
                redirectAttributes.addFlashAttribute("error", "Bid not found");
                return "redirect:/users/receiveBid";
            }

            Bid bid = bidOpt.get();

            if (!bid.getCar().getSeller().getId().equals(user.getId()) && !user.isAdmin()) {
                redirectAttributes.addFlashAttribute("error", "You don't have permission to accept this bid");
                return "redirect:/users/receiveBid";
            }

            bidService.acceptBid(id, response);

            redirectAttributes.addFlashAttribute("message", "Bid accepted successfully");
            return "redirect:/users/receiveBid";

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error: " + e.getMessage());
            return "redirect:/users/receiveBid";
        }
    }

    @PostMapping("/bid/reject/{id}")
    public String rejectBid(@PathVariable Long id,
                            @RequestParam(required = false) String response,
                            Authentication authentication,
                            RedirectAttributes redirectAttributes) {
        try {
            String username = authentication.getName();
            User user = userDetailsService.getUserByUsername(username);

            Optional<Bid> bidOpt = bidService.getBidById(id);
            if (bidOpt.isEmpty()) {
                redirectAttributes.addFlashAttribute("error", "Bid not found");
                return "redirect:/users/receiveBid";
            }

            Bid bid = bidOpt.get();

            if (!bid.getCar().getSeller().getId().equals(user.getId()) && !user.isAdmin()) {
                redirectAttributes.addFlashAttribute("error", "You don't have permission to reject this bid");
                return "redirect:/users/receiveBid";
            }

            bidService.rejectBid(id, response);

            redirectAttributes.addFlashAttribute("message", "Bid rejected");
            return "redirect:/users/receiveBid";

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error: " + e.getMessage());
            return "redirect:/users/receiveBid";
        }
    }
}
