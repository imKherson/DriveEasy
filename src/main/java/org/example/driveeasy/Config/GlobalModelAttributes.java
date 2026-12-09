package org.example.driveeasy.Config;

import org.example.driveeasy.Entity.User;
import org.example.driveeasy.Service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.Collections;

@ControllerAdvice
public class GlobalModelAttributes {

    private final NotificationService notificationService;
    private final CusDetailsServ userDetailsService;

    @Autowired
    public GlobalModelAttributes(NotificationService notificationService,
                                 CusDetailsServ userDetailsService) {
        this.notificationService = notificationService;
        this.userDetailsService = userDetailsService;
    }

    @ModelAttribute
    public void populateNotifications(Authentication authentication, Model model) {
        if (authentication != null && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken)) {
            try {
                User user = userDetailsService.getUserByUsername(authentication.getName());
                model.addAttribute("recentNotifications", notificationService.getRecentNotifications(user));
                model.addAttribute("unreadNotificationCount", notificationService.getUnreadCount(user));
            } catch (Exception e) {
                model.addAttribute("recentNotifications", Collections.emptyList());
                model.addAttribute("unreadNotificationCount", 0L);
            }
        }
    }
}
