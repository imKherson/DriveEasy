package org.example.driveeasy.Controller;

import jakarta.validation.Valid;
import org.example.driveeasy.Config.CusDetailsServ;
import org.example.driveeasy.Entity.Car;
import org.example.driveeasy.Entity.TestDrive;
import org.example.driveeasy.Entity.User;
import org.example.driveeasy.Service.CarService;
import org.example.driveeasy.Service.TestDriveService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Optional;

@Controller
@RequestMapping("/testDrives")
public class TestDriveController {

    private final TestDriveService testDriveService;
    private final CarService carService;
    private final CusDetailsServ userDetailsService;

    @Autowired
    public TestDriveController(TestDriveService testDriveService,
                               CarService carService,
                               CusDetailsServ userDetailsService) {
        this.testDriveService = testDriveService;
        this.carService = carService;
        this.userDetailsService = userDetailsService;
    }

    @GetMapping("/book/{carId}")
    public String showBookingForm(@PathVariable Long carId,
                                  Authentication authentication,
                                  Model model,
                                  RedirectAttributes redirectAttributes) {
        Optional<Car> carOpt = carService.getCarById(carId);

        if (carOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Car not found");
            return "redirect:/cars/search";
        }

        Car car = carOpt.get();
        if (!"ACTIVE".equals(car.getStatus())) {
            redirectAttributes.addFlashAttribute("error", "This car is not available for test drives");
            return "redirect:/cars/search";
        }

        User user = userDetailsService.getUserByUsername(authentication.getName());
        if (car.getSeller().getId().equals(user.getId())) {
            redirectAttributes.addFlashAttribute("error", "You cannot book a test drive for your own car");
            return "redirect:/cars/detail/" + carId;
        }

        TestDrive testDrive = new TestDrive();
        testDrive.setCar(car);

        model.addAttribute("testDrive", testDrive);
        model.addAttribute("car", car);

        return "testDrives";
    }

    @PostMapping("/book/{carId}")
    public String bookTestDrive(@PathVariable Long carId,
                                @Valid @ModelAttribute("testDrive") TestDrive testDrive,
                                BindingResult bindingResult,
                                Authentication authentication,
                                Model model,
                                RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            carService.getCarById(carId).ifPresent(car -> model.addAttribute("car", car));
            return "testDrives";
        }

        try {
            String username = authentication.getName();
            User user = userDetailsService.getUserByUsername(username);

            Optional<Car> carOpt = carService.getCarById(carId);
            if (carOpt.isEmpty()) {
                redirectAttributes.addFlashAttribute("error", "Car not found");
                return "redirect:/cars/search";
            }

            Car car = carOpt.get();

            if (car.getSeller().getId().equals(user.getId())) {
                redirectAttributes.addFlashAttribute("error", "You cannot book a test drive for your own car");
                return "redirect:/cars/detail/" + carId;
            }

            testDrive.setCar(car);
            testDrive.setUser(user);

            testDriveService.bookTestDrive(testDrive);

            redirectAttributes.addFlashAttribute("message",
                    "Test drive booked successfully! Waiting for admin approval.");
            return "redirect:/users/myTestDrive";

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error: " + e.getMessage());
            return "redirect:/testDrives/book/" + carId;
        }
    }

    @GetMapping("/view/{id}")
    public String viewTestDrive(@PathVariable Long id,
                                Authentication authentication,
                                Model model,
                                RedirectAttributes redirectAttributes) {
        Optional<TestDrive> testDriveOpt = testDriveService.getTestDriveById(id);

        if (testDriveOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Test drive not found");
            return "redirect:/users/myTestDrive";
        }

        TestDrive testDrive = testDriveOpt.get();
        String username = authentication.getName();
        User user = userDetailsService.getUserByUsername(username);

        boolean isOwner = testDrive.getUser().getId().equals(user.getId());
        boolean isCarOwner = testDrive.getCar().getSeller().getId().equals(user.getId());
        boolean isAdmin = user.isAdmin();

        if (!isOwner && !isCarOwner && !isAdmin) {
            redirectAttributes.addFlashAttribute("error", "You don't have permission to view this test drive");
            return "redirect:/users/myTestDrive";
        }

        model.addAttribute("testDrive", testDrive);
        return "testDrive/view-testDrive";
    }

    @GetMapping("/edit/{id}")
    public String showEditForm(@PathVariable Long id,
                               Authentication authentication,
                               Model model,
                               RedirectAttributes redirectAttributes) {
        Optional<TestDrive> testDriveOpt = testDriveService.getTestDriveById(id);

        if (testDriveOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Test drive not found");
            return "redirect:/users/myTestDrive";
        }

        TestDrive testDrive = testDriveOpt.get();
        String username = authentication.getName();
        User user = userDetailsService.getUserByUsername(username);

        if (!testDrive.getUser().getId().equals(user.getId())) {
            redirectAttributes.addFlashAttribute("error", "You can only edit your own test drives");
            return "redirect:/users/myTestDrive";
        }

        if (!testDrive.isPending()) {
            redirectAttributes.addFlashAttribute("error", "You can only edit pending test drives");
            return "redirect:/users/myTestDrive";
        }

        model.addAttribute("testDrive", testDrive);
        model.addAttribute("car", testDrive.getCar());

        return "testDrive/edit-testDrive";
    }


    @PostMapping("/edit/{id}")
    public String editTestDrive(@PathVariable Long id,
                                @Valid @ModelAttribute("testDrive") TestDrive testDrive,
                                BindingResult bindingResult,
                                Authentication authentication,
                                Model model,
                                RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            testDriveService.getTestDriveById(id).ifPresent(existing -> model.addAttribute("car", existing.getCar()));
            return "testDrive/edit-testDrive";
        }

        try {
            String username = authentication.getName();
            User user = userDetailsService.getUserByUsername(username);

            Optional<TestDrive> existingOpt = testDriveService.getTestDriveById(id);
            if (existingOpt.isEmpty()) {
                redirectAttributes.addFlashAttribute("error", "Test drive not found");
                return "redirect:/users/myTestDrive";
            }

            TestDrive existing = existingOpt.get();
            if (!existing.getUser().getId().equals(user.getId())) {
                redirectAttributes.addFlashAttribute("error", "You can only edit your own test drives");
                return "redirect:/users/myTestDrive";
            }

            testDriveService.updateTestDrive(id, testDrive);

            redirectAttributes.addFlashAttribute("message", "Test drive updated successfully");
            return "redirect:/users/myTestDrive";

        } catch (Exception e) {
            model.addAttribute("error", "Error: " + e.getMessage());
            testDriveService.getTestDriveById(id).ifPresent(existing -> model.addAttribute("car", existing.getCar()));
            return "testDrive/edit-testDrive";
        }
    }

    @PostMapping("/cancel/{id}")
    public String cancelTestDrive(@PathVariable Long id,
                                  Authentication authentication,
                                  RedirectAttributes redirectAttributes) {
        try {
            String username = authentication.getName();
            User user = userDetailsService.getUserByUsername(username);

            testDriveService.cancelTestDrive(id, user.getId());
            redirectAttributes.addFlashAttribute("message", "Test drive cancelled successfully");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error: " + e.getMessage());
        }
        return "redirect:/users/myTestDrive";
    }

    @GetMapping("/booked-slots")
    @ResponseBody
    public java.util.List<String> getBookedSlots(@RequestParam Long carId,
                                                 @RequestParam String date) {
        Optional<Car> carOpt = carService.getCarById(carId);
        if (carOpt.isEmpty() || date == null || date.isBlank()) {
            return java.util.Collections.emptyList();
        }
        java.time.LocalDate appointmentDate = java.time.LocalDate.parse(date);
        return testDriveService.getBookedTimeSlots(carOpt.get(), appointmentDate);
    }
}