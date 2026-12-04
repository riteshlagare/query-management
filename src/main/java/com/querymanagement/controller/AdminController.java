package com.querymanagement.controller;

import com.querymanagement.dto.QueryResponseForm;
import com.querymanagement.model.Category;
import com.querymanagement.model.Priority;
import com.querymanagement.model.QueryStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import com.querymanagement.model.UserQuery;
import com.querymanagement.service.QueryService;
import com.querymanagement.service.UserService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

/** Everything under /admin/** — SecurityConfig only lets ROLE_ADMIN in. */
@Controller
public class AdminController {

    private static final int PAGE_SIZE = 10;

    private final UserService userService;
    private final QueryService queryService;

    public AdminController(UserService userService, QueryService queryService) {
        this.userService = userService;
        this.queryService = queryService;
    }

    @GetMapping("/admin/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("totalUsers", userService.countUsers());
        model.addAttribute("activeUsers", userService.countActiveUsers());
        model.addAttribute("stats", queryService.statsForAll());
        model.addAttribute("openQueries", queryService.findAll(QueryStatus.OPEN).stream().limit(10).toList());
        return "admin/dashboard";
    }

    @GetMapping("/admin/users")
    public String users(Model model) {
        model.addAttribute("users", userService.findAllUsers());
        return "admin/users";
    }

    @GetMapping("/admin/users/{id}")
    public String userDetail(@PathVariable Long id, Model model) {
        model.addAttribute("user", userService.getById(id));
        return "admin/user-detail";
    }

    @PostMapping("/admin/users/{id}/toggle")
    public String toggleUser(@PathVariable Long id, Principal principal,
                             RedirectAttributes redirectAttributes) {
        try {
            userService.toggleUserStatus(id, principal.getName());
            redirectAttributes.addFlashAttribute("success", "User status updated.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/users";
    }

    @GetMapping("/admin/queries")
    public String queries(@RequestParam(required = false) QueryStatus status,
                          @RequestParam(required = false) Priority priority,
                          @RequestParam(required = false) Category category,
                          @RequestParam(name = "q", required = false) String search,
                          @RequestParam(defaultValue = "0") int page,
                          Model model) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), PAGE_SIZE, Sort.by("createdAt").descending());
        Page<UserQuery> result = queryService.search(null, status, priority, category, search, pageable);
        model.addAttribute("queries", result.getContent());
        model.addAttribute("page", result);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("selectedPriority", priority);
        model.addAttribute("selectedCategory", category);
        model.addAttribute("search", search);
        model.addAttribute("statuses", QueryStatus.values());
        model.addAttribute("priorities", Priority.values());
        model.addAttribute("categories", Category.values());
        return "admin/queries";
    }

    @GetMapping("/admin/queries/{id}")
    public String queryDetail(@PathVariable Long id, Model model) {
        UserQuery query = queryService.getQuery(id);
        QueryResponseForm form = new QueryResponseForm();
        form.setStatus(query.getStatus());
        form.setAdminResponse(query.getAdminResponse());
        model.addAttribute("query", query);
        model.addAttribute("responseForm", form);
        model.addAttribute("statuses", QueryStatus.values());
        return "admin/query-detail";
    }

    /** Quick action buttons in the list: mark a query In Progress / Resolved / Closed in one click. */
    @PostMapping("/admin/queries/{id}/status")
    public String quickStatus(@PathVariable Long id,
                              @RequestParam QueryStatus status,
                              @RequestParam(required = false) QueryStatus filter,
                              RedirectAttributes redirectAttributes) {
        queryService.updateStatus(id, status);
        redirectAttributes.addFlashAttribute("success", "Query #" + id + " marked " + status.getLabel() + ".");
        return filter == null ? "redirect:/admin/queries" : "redirect:/admin/queries?status=" + filter;
    }

    @PostMapping("/admin/queries/{id}/respond")
    public String respond(@PathVariable Long id,
                          @Valid @ModelAttribute("responseForm") QueryResponseForm form,
                          BindingResult result,
                          Model model,
                          RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            model.addAttribute("query", queryService.getQuery(id));
            model.addAttribute("statuses", QueryStatus.values());
            return "admin/query-detail";
        }
        queryService.respond(id, form);
        redirectAttributes.addFlashAttribute("success", "Response saved.");
        return "redirect:/admin/queries/" + id;
    }
}
