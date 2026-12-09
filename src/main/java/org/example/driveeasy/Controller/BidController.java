package org.example.driveeasy.Controller;

import jakarta.validation.Valid;
import org.example.driveeasy.Config.CusDetailsServ;
import org.example.driveeasy.Entity.Bid;
import org.example.driveeasy.Entity.Car;
import org.example.driveeasy.Entity.User;
import org.example.driveeasy.Service.BidService;
import org.example.driveeasy.Service.CarService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/submitBid")
public class BidController {

    private final BidService bidService;
    private final CarService carService;
    private final CusDetailsServ userDetailsService;

    @Autowired
    public BidController(BidService bidService,
                         CarService carService,
                         CusDetailsServ userDetailsService) {
        this.bidService = bidService;
        this.carService = carService;
        this.userDetailsService = userDetailsService;
    }

    @GetMapping("/submit/{carId}")
    public String showBidForm(@PathVariable Long carId,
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
            redirectAttributes.addFlashAttribute("error", "This car is not available for bidding");
            return "redirect:/cars/search";
        }

        User user = userDetailsService.getUserByUsername(authentication.getName());
        if (car.getSeller().getId().equals(user.getId())) {
            redirectAttributes.addFlashAttribute("error", "You cannot bid on your own car");
            return "redirect:/cars/detail/" + carId;
        }

        Bid bid = new Bid();
        bid.setCar(car);

        List<Bid> existingBids = bidService.getBidsByCar(car);
        Optional<Bid> highestBid = bidService.getHighestBidForCar(car);

        model.addAttribute("bid", bid);
        model.addAttribute("car", car);
        model.addAttribute("existingBids", existingBids);
        model.addAttribute("highestBid", highestBid.orElse(null));

        return "submitBid";
    }

    @PostMapping("/submit/{carId}")
    public String submitBid(@PathVariable Long carId,
                            @Valid @ModelAttribute("bid") Bid bid,
                            BindingResult bindingResult,
                            Authentication authentication,
                            Model model,
                            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            carService.getCarById(carId).ifPresent(car -> model.addAttribute("car", car));
            return "submitBid";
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

            if (!bidService.canUserBidOnCar(user, car)) {
                redirectAttributes.addFlashAttribute("error", "You cannot bid on this car");
                return "redirect:/cars/detail/" + carId;
            }

            bid.setCar(car);
            bid.setBidder(user);

            bidService.submitBid(bid);

            redirectAttributes.addFlashAttribute("message",
                    "Bid submitted successfully! The seller will review your offer.");
            return "redirect:/users/myBid";

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error: " + e.getMessage());
            return "redirect:/submitBid/submit/" + carId;
        }
    }

    @GetMapping("/view/{id}")
    public String viewBid(@PathVariable Long id,
                          Authentication authentication,
                          Model model,
                          RedirectAttributes redirectAttributes) {
        Optional<Bid> bidOpt = bidService.getBidById(id);

        if (bidOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Bid not found");
            return "redirect:/users/myBid";
        }

        Bid bid = bidOpt.get();
        String username = authentication.getName();
        User user = userDetailsService.getUserByUsername(username);

        boolean isBidder = bid.getBidder().getId().equals(user.getId());
        boolean isCarOwner = bid.getCar().getSeller().getId().equals(user.getId());
        boolean isAdmin = user.isAdmin();

        if (!isBidder && !isCarOwner && !isAdmin) {
            redirectAttributes.addFlashAttribute("error", "You don't have permission to view this bid");
            return "redirect:/cars/search";
        }

        model.addAttribute("bid", bid);
        model.addAttribute("isBidder", isBidder);
        model.addAttribute("isCarOwner", isCarOwner);

        return "submitBid/view-bid";
    }

    @GetMapping("/car/{carId}")
    public String viewCarBids(@PathVariable Long carId,
                              Authentication authentication,
                              Model model,
                              RedirectAttributes redirectAttributes) {
        Optional<Car> carOpt = carService.getCarById(carId);

        if (carOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Car not found");
            return "redirect:/cars/search";
        }

        Car car = carOpt.get();
        String username = authentication.getName();
        User user = userDetailsService.getUserByUsername(username);

        if (!car.getSeller().getId().equals(user.getId()) && !user.isAdmin()) {
            redirectAttributes.addFlashAttribute("error", "You don't have permission to view bids for this car");
            return "redirect:/cars/search";
        }

        List<Bid> bids = bidService.getBidsByCar(car);
        Optional<Bid> highestBid = bidService.getHighestBidForCar(car);

        model.addAttribute("car", car);
        model.addAttribute("bids", bids);
        model.addAttribute("highestBid", highestBid.orElse(null));

        return "submitBid/car-bids";
    }

    @PostMapping("/accept/{id}")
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

    @PostMapping("/reject/{id}")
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

    @PostMapping("/withdraw/{id}")
    public String withdrawBid(@PathVariable Long id,
                              Authentication authentication,
                              RedirectAttributes redirectAttributes) {
        try {
            String username = authentication.getName();
            User user = userDetailsService.getUserByUsername(username);

            bidService.withdrawBid(id, user.getId());

            redirectAttributes.addFlashAttribute("message", "Bid withdrawn successfully");
            redirectAttributes.addFlashAttribute("alertType", "success");
        } catch (IllegalStateException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            redirectAttributes.addFlashAttribute("alertType", "danger");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Unable to withdraw bid: " + e.getMessage());
            redirectAttributes.addFlashAttribute("alertType", "danger");
        }

        return "redirect:/users/myBid";
    }

    @GetMapping("/edit/{id}")
    public String showEditForm(@PathVariable Long id,
                               Authentication authentication,
                               Model model,
                               RedirectAttributes redirectAttributes) {
        try {
            Optional<Bid> bidOpt = bidService.getBidById(id);

            if (bidOpt.isEmpty()) {
                redirectAttributes.addFlashAttribute("error", "Bid not found");
                return "redirect:/users/myBid";
            }

            Bid bid = bidOpt.get();
            String username = authentication.getName();
            User user = userDetailsService.getUserByUsername(username);

            if (!bid.getBidder().getId().equals(user.getId())) {
                redirectAttributes.addFlashAttribute("error", "You can only edit your own bids");
                return "redirect:/users/myBid";
            }

            if (!bid.isPending()) {
                redirectAttributes.addFlashAttribute("error", "You can only edit pending bids");
                return "redirect:/users/myBid";
            }

            model.addAttribute("bid", bid);
            return "submitBid/edit-bid";

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error loading bid: " + e.getMessage());
            return "redirect:/users/myBid";
        }
    }

    @PostMapping("/edit/{id}")
    public String editBid(@PathVariable Long id,
                          @Valid @ModelAttribute("bid") Bid bid,
                          BindingResult bindingResult,
                          Authentication authentication,
                          Model model,
                          RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            bidService.getBidById(id).ifPresent(existing -> model.addAttribute("bid", existing));
            return "submitBid/edit-bid";
        }

        try {
            String username = authentication.getName();
            User user = userDetailsService.getUserByUsername(username);

            Optional<Bid> existingOpt = bidService.getBidById(id);
            if (existingOpt.isEmpty()) {
                redirectAttributes.addFlashAttribute("error", "Bid not found");
                return "redirect:/users/myBid";
            }

            Bid existing = existingOpt.get();
            if (!existing.getBidder().getId().equals(user.getId())) {
                redirectAttributes.addFlashAttribute("error", "You can only edit your own bids");
                return "redirect:/users/myBid";
            }

            if (!existing.isPending()) {
                redirectAttributes.addFlashAttribute("error", "You can only edit pending bids");
                return "redirect:/users/myBid";
            }

            bidService.updateBid(id, bid.getBidAmount());

            redirectAttributes.addFlashAttribute("message", "Bid updated successfully");
            redirectAttributes.addFlashAttribute("alertType", "success");
            return "redirect:/users/myBid";

        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("bid", bid);
            return "submitBid/edit-bid";
        } catch (Exception e) {
            model.addAttribute("error", "Error updating bid: " + e.getMessage());
            model.addAttribute("bid", bid);
            return "submitBid/edit-bid";
        }
    }
}
