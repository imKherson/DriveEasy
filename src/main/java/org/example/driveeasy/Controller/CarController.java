package org.example.driveeasy.Controller;

import jakarta.validation.Valid;
import org.example.driveeasy.Config.CusDetailsServ;
import org.example.driveeasy.Entity.Car;
import org.example.driveeasy.Entity.User;
import org.example.driveeasy.Service.CarService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/cars")
public class CarController {

    private final CarService carService;
    private final CusDetailsServ userDetailsService;

    @Value("${file.upload-dir:uploads/car-images}")
    private String uploadDir;

    @Autowired
    public CarController(CarService carService, CusDetailsServ userDetailsService) {
        this.carService = carService;
        this.userDetailsService = userDetailsService;
    }

    @GetMapping("/detail/{id}")
    public String carDetail(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        Optional<Car> car = carService.getCarById(id);

        if (car.isPresent()) {
            model.addAttribute("car", car.get());
            return "cars/carDetails";
        } else {
            redirectAttributes.addFlashAttribute("error", "Car not found");
            return "redirect:/cars/search";
        }
    }

    @GetMapping("/search")
    public String searchCars(
            @RequestParam(required = false) String make,
            @RequestParam(required = false) String model,
            @RequestParam(required = false) Integer minYear,
            @RequestParam(required = false) Integer maxYear,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            Model modelObj) {

        List<Car> cars = carService.searchCars(make, model, minYear, maxYear, minPrice, maxPrice);

        modelObj.addAttribute("cars", cars);
        modelObj.addAttribute("searchMake", make != null ? make : "");
        modelObj.addAttribute("searchModel", model != null ? model : "");
        modelObj.addAttribute("minYear", minYear);
        modelObj.addAttribute("maxYear", maxYear);
        modelObj.addAttribute("minPrice", minPrice);
        modelObj.addAttribute("maxPrice", maxPrice);
        modelObj.addAttribute("latestCar", carService.getLatestActiveCar().orElse(null));
        modelObj.addAttribute("popularCar", carService.getPopularActiveCar().orElse(null));

        return "cars/searchCar";
    }

    @GetMapping("/add")
    public String showAddCarForm(Model model) {
        model.addAttribute("car", new Car());
        return "cars/addCar";
    }

    @PostMapping("/add")
    public String addCar(@Valid @ModelAttribute("car") Car car,
                         BindingResult bindingResult,
                         @RequestParam(value = "imageFiles", required = false) MultipartFile[] imageFiles,
                         Authentication authentication,
                         Model model,
                         RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            return "cars/addCar";
        }

        try {
            String username = authentication.getName();
            User seller = userDetailsService.getUserByUsername(username);
            car.setSeller(seller);

            carService.saveCarWithImages(car, uploadDir, imageFiles);

            redirectAttributes.addFlashAttribute("message", "Car posted successfully!");
            return "redirect:/users/myCar";

        } catch (Exception e) {
            model.addAttribute("error", "Error posting car: " + e.getMessage());
            return "cars/addCar";
        }
    }

    @GetMapping("/edit/{id}")
    public String showEditCarForm(@PathVariable Long id,
                                  Authentication authentication,
                                  Model model,
                                  RedirectAttributes redirectAttributes) {
        Optional<Car> carOpt = carService.getCarById(id);

        if (carOpt.isPresent()) {
            Car car = carOpt.get();
            String username = authentication.getName();
            User user = userDetailsService.getUserByUsername(username);

            if (!car.getSeller().getId().equals(user.getId()) && !user.isAdmin()) {
                redirectAttributes.addFlashAttribute("error", "You don't have permission to edit this car");
                return "redirect:/cars/search";
            }

            model.addAttribute("car", car);
            return "cars/editCar";
        } else {
            redirectAttributes.addFlashAttribute("error", "Car not found");
            return "redirect:/cars/search";
        }
    }

    @PostMapping("/edit/{id}")
    public String editCar(@PathVariable Long id,
                          @Valid @ModelAttribute("car") Car car,
                          BindingResult bindingResult,
                          @RequestParam(value = "imageFiles", required = false) MultipartFile[] imageFiles,
                          Authentication authentication,
                          Model model,
                          RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            return "cars/editCar";
        }

        try {
            String username = authentication.getName();
            User user = userDetailsService.getUserByUsername(username);

            Optional<Car> existingCarOpt = carService.getCarById(id);
            if (existingCarOpt.isEmpty()) {
                redirectAttributes.addFlashAttribute("error", "Car not found");
                return "redirect:/cars/search";
            }

            Car existingCar = existingCarOpt.get();
            if (!existingCar.getSeller().getId().equals(user.getId()) && !user.isAdmin()) {
                redirectAttributes.addFlashAttribute("error", "You don't have permission to edit this car");
                return "redirect:/cars/search";
            }

            carService.updateCarWithImages(id, car, uploadDir, imageFiles);

            redirectAttributes.addFlashAttribute("message", "Car updated successfully!");
            return "redirect:/users/myCar";

        } catch (Exception e) {
            model.addAttribute("error", "Error updating car: " + e.getMessage());
            return "cars/editCar";
        }
    }

    @PostMapping("/user/activate/{id}")
    public String activateCarByUser(@PathVariable Long id,
                                    Authentication authentication,
                                    RedirectAttributes redirectAttributes) {
        try {
            String username = authentication.getName();
            User user = userDetailsService.getUserByUsername(username);

            Optional<Car> carOpt = carService.getCarById(id);
            if (carOpt.isEmpty()) {
                redirectAttributes.addFlashAttribute("error", "Car not found");
                return "redirect:/users/myCar";
            }

            Car car = carOpt.get();
            if (!car.getSeller().getId().equals(user.getId()) && !user.isAdmin()) {
                redirectAttributes.addFlashAttribute("error", "You can only activate your own cars");
                return "redirect:/users/myCar";
            }

            carService.activateCar(id);
            redirectAttributes.addFlashAttribute("message", "Car activated successfully");

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error: " + e.getMessage());
        }

        return "redirect:/users/myCar";
    }

    @PostMapping("/deactivate/{id}")
    public String deactivateCar(@PathVariable Long id,
                                Authentication authentication,
                                RedirectAttributes redirectAttributes) {
        try {
            String username = authentication.getName();
            User user = userDetailsService.getUserByUsername(username);

            Optional<Car> carOpt = carService.getCarById(id);
            if (carOpt.isEmpty()) {
                redirectAttributes.addFlashAttribute("error", "Car not found");
                return "redirect:/cars/search";
            }

            Car car = carOpt.get();
            if (!car.getSeller().getId().equals(user.getId()) && !user.isAdmin()) {
                redirectAttributes.addFlashAttribute("error", "You don't have permission to deactivate this car");
                return "redirect:/cars/search";
            }

            carService.deactivateCar(id);
            redirectAttributes.addFlashAttribute("message", "Car deactivated successfully");

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error: " + e.getMessage());
        }

        return "redirect:/users/myCar";
    }

    @PostMapping("/delete/{id}")
    public String deleteCar(@PathVariable Long id,
                            Authentication authentication,
                            RedirectAttributes redirectAttributes) {
        try {
            String username = authentication.getName();
            User user = userDetailsService.getUserByUsername(username);

            Optional<Car> carOpt = carService.getCarById(id);
            if (carOpt.isEmpty()) {
                redirectAttributes.addFlashAttribute("error", "Car not found");
                return "redirect:/cars/search";
            }

            Car car = carOpt.get();
            if (!car.getSeller().getId().equals(user.getId()) && !user.isAdmin()) {
                redirectAttributes.addFlashAttribute("error", "You don't have permission to delete this car");
                return "redirect:/cars/search";
            }

            carService.deleteCar(id);
            redirectAttributes.addFlashAttribute("message", "Car deleted successfully");

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error: " + e.getMessage());
        }

        return "redirect:/users/myCar";
    }
}
