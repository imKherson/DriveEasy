package org.example.driveeasy.Controller;

import org.example.driveeasy.Config.CusDetailsServ;
import org.example.driveeasy.Entity.Notification;
import org.example.driveeasy.Entity.User;
import org.example.driveeasy.Service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/notifications")
public class NotificationController {

    private final NotificationService notificationService;
    private final CusDetailsServ userDetailsService;

    @Autowired
    public NotificationController(NotificationService notificationService,
                                  CusDetailsServ userDetailsService) {
        this.notificationService = notificationService;
        this.userDetailsService = userDetailsService;
    }

    @GetMapping("/read/{id}")
    public String readAndRedirect(@PathVariable Long id, Authentication authentication) {
        User user = userDetailsService.getUserByUsername(authentication.getName());
        Notification notification = notificationService.markAsReadAndGet(id, user);
        String targetUrl = (notification.getLinkUrl() != null && !notification.getLinkUrl().isBlank())
                ? notification.getLinkUrl()
                : "/users/dashboard";
        return "redirect:" + targetUrl;
    }

    @PostMapping("/mark-all-read")
    @ResponseBody
    public ResponseEntity<Void> markAllRead(Authentication authentication) {
        User user = userDetailsService.getUserByUsername(authentication.getName());
        notificationService.markAllAsRead(user);
        return ResponseEntity.ok().build();
    }
}
