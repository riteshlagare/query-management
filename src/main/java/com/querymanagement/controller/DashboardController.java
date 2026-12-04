package com.querymanagement.controller;

import com.querymanagement.model.User;
import com.querymanagement.service.QueryService;
import com.querymanagement.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.security.Principal;

@Controller
public class DashboardController {

    private final UserService userService;
    private final QueryService queryService;

    public DashboardController(UserService userService, QueryService queryService) {
        this.userService = userService;
        this.queryService = queryService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Principal principal, Model model) {
        User user = userService.getByEmail(principal.getName());
        model.addAttribute("user", user);
        model.addAttribute("stats", queryService.statsForUser(user));
        model.addAttribute("recentQueries", queryService.findByUser(user).stream().limit(5).toList());
        return "dashboard";
    }

    @GetMapping("/profile")
    public String profile(Principal principal, Model model) {
        model.addAttribute("user", userService.getByEmail(principal.getName()));
        return "profile";
    }
}
