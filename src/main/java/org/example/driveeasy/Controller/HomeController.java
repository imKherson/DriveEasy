package org.example.driveeasy.Controller;

import org.example.driveeasy.Entity.Car;
import org.example.driveeasy.Service.CarService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@Controller
public class HomeController {
    private final CarService carService;

    @Autowired
    public HomeController(CarService carService) {
        this.carService = carService;
    }

    @GetMapping({"/", "/home"})
    public String home(Model model) {
        List<Car> activeCars = carService.getActiveCars();
        model.addAttribute("cars", activeCars);
        model.addAttribute("totalCars", activeCars.size());
        model.addAttribute("latestCar", carService.getLatestActiveCar().orElse(null));
        model.addAttribute("popularCar", carService.getPopularActiveCar().orElse(null));
        return "home";
    }

    @GetMapping("/about")
    public String aboutUs() {
        return "about";
    }

    @GetMapping("/contact")
    public String contactUs() {
        return "contact";
    }
}
