package com.querymanagement.controller;

import com.querymanagement.dto.QueryForm;
import com.querymanagement.model.Category;
import com.querymanagement.model.Priority;
import com.querymanagement.model.QueryStatus;
import com.querymanagement.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.RequestParam;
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
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

/** Pages a normal user uses to raise and track their own queries. */
@Controller
public class QueryController {

    private final UserService userService;
    private final QueryService queryService;

    public QueryController(UserService userService, QueryService queryService) {
        this.userService = userService;
        this.queryService = queryService;
    }

    @GetMapping("/queries")
    public String myQueries(@RequestParam(required = false) QueryStatus status,
                            @RequestParam(name = "q", required = false) String search,
                            @RequestParam(defaultValue = "0") int page,
                            Principal principal, Model model) {
        User user = userService.getByEmail(principal.getName());
        Pageable pageable = PageRequest.of(Math.max(page, 0), 10, Sort.by("createdAt").descending());
        Page<UserQuery> result = queryService.search(user, status, null, null, search, pageable);
        model.addAttribute("queries", result.getContent());
        model.addAttribute("page", result);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("search", search);
        model.addAttribute("statuses", QueryStatus.values());
        return "queries/list";
    }

    @GetMapping("/queries/new")
    public String newQueryForm(Model model) {
        model.addAttribute("queryForm", new QueryForm());
        addFormOptions(model);
        return "queries/new";
    }

    @PostMapping("/queries")
    public String createQuery(@Valid @ModelAttribute("queryForm") QueryForm form,
                              BindingResult result,
                              Principal principal,
                              Model model,
                              RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            addFormOptions(model);
            return "queries/new";
        }
        User user = userService.getByEmail(principal.getName());
        UserQuery saved = queryService.createQuery(user, form);
        redirectAttributes.addFlashAttribute("success", "Your query has been submitted.");
        return "redirect:/queries/" + saved.getId();
    }

    @GetMapping("/queries/{id}")
    public String viewQuery(@PathVariable Long id, Principal principal, Model model) {
        User user = userService.getByEmail(principal.getName());
        model.addAttribute("query", queryService.getQueryForUser(id, user));
        return "queries/detail";
    }

    private void addFormOptions(Model model) {
        model.addAttribute("priorities", Priority.values());
        model.addAttribute("categories", Category.values());
    }
}
