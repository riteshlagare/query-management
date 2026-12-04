package com.querymanagement;

import com.querymanagement.dto.QueryForm;
import com.querymanagement.dto.QueryResponseForm;
import com.querymanagement.dto.QueryStats;
import com.querymanagement.dto.UserRegistrationDto;
import com.querymanagement.exception.ResourceNotFoundException;
import com.querymanagement.model.Category;
import com.querymanagement.model.Priority;
import com.querymanagement.model.QueryStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import com.querymanagement.model.User;
import com.querymanagement.model.UserQuery;
import com.querymanagement.service.QueryService;
import com.querymanagement.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class QueryServiceTest {

    @Autowired
    private UserService userService;
    @Autowired
    private QueryService queryService;

    private User newUser(String email) {
        UserRegistrationDto dto = new UserRegistrationDto();
        dto.setFirstName("Test");
        dto.setLastName("User");
        dto.setEmail(email);
        dto.setPassword("secret123");
        return userService.registerNewUser(dto);
    }

    private QueryForm form(String subject) {
        QueryForm form = new QueryForm();
        form.setSubject(subject);
        form.setDescription("Some description");
        return form;
    }

    @Test
    void newQueryStartsOpen() {
        User user = newUser("a@example.com");
        UserQuery q = queryService.createQuery(user, form("Cannot log in"));
        assertEquals(QueryStatus.OPEN, q.getStatus());
        assertNotNull(q.getCreatedAt());
    }

    @Test
    void userCannotSeeSomeoneElsesQuery() {
        User owner = newUser("owner@example.com");
        User other = newUser("other@example.com");
        UserQuery q = queryService.createQuery(owner, form("Private"));

        assertEquals(q.getId(), queryService.getQueryForUser(q.getId(), owner).getId());
        assertThrows(ResourceNotFoundException.class,
                () -> queryService.getQueryForUser(q.getId(), other));
    }

    @Test
    void adminResponseUpdatesStatusAndText() {
        User user = newUser("b@example.com");
        UserQuery q = queryService.createQuery(user, form("Help"));

        QueryResponseForm response = new QueryResponseForm();
        response.setStatus(QueryStatus.RESOLVED);
        response.setAdminResponse("  Fixed.  ");
        UserQuery updated = queryService.respond(q.getId(), response);

        assertEquals(QueryStatus.RESOLVED, updated.getStatus());
        assertEquals("Fixed.", updated.getAdminResponse());
    }

    @Test
    void quickStatusChangeWorks() {
        User user = newUser("d@example.com");
        UserQuery q = queryService.createQuery(user, form("Quick"));
        assertEquals(QueryStatus.RESOLVED, queryService.updateStatus(q.getId(), QueryStatus.RESOLVED).getStatus());
    }

    @Test
    void searchFiltersByTextPriorityAndCategory() {
        User user = newUser("s@example.com");
        QueryForm urgent = form("Zebra printer broken");
        urgent.setPriority(Priority.HIGH);
        urgent.setCategory(Category.TECHNICAL);
        queryService.createQuery(user, urgent);
        queryService.createQuery(user, form("Zebra invoice question"));

        PageRequest first = PageRequest.of(0, 10);
        assertEquals(2, queryService.search(user, null, null, null, "zebra", first).getTotalElements());
        assertEquals(1, queryService.search(user, null, Priority.HIGH, null, "zebra", first).getTotalElements());
        assertEquals(1, queryService.search(user, null, null, Category.TECHNICAL, "ZEBRA", first).getTotalElements());
        assertEquals(0, queryService.search(user, null, null, null, "nomatch", first).getTotalElements());
    }

    @Test
    void searchIsPagedAndScopedToOwner() {
        User user = newUser("p@example.com");
        User other = newUser("q@example.com");
        for (int i = 0; i < 5; i++) {
            queryService.createQuery(user, form("Paged " + i));
        }
        queryService.createQuery(other, form("Paged other"));

        Page<UserQuery> page = queryService.search(user, null, null, null, "paged", PageRequest.of(0, 2));
        assertEquals(5, page.getTotalElements());
        assertEquals(3, page.getTotalPages());
        assertEquals(2, page.getContent().size());
    }

    @Test
    void statsCountPerStatus() {
        User user = newUser("c@example.com");
        UserQuery q1 = queryService.createQuery(user, form("One"));
        queryService.createQuery(user, form("Two"));

        QueryResponseForm response = new QueryResponseForm();
        response.setStatus(QueryStatus.IN_PROGRESS);
        queryService.respond(q1.getId(), response);

        QueryStats stats = queryService.statsForUser(user);
        assertEquals(1, stats.getOpen());
        assertEquals(1, stats.getInProgress());
        assertEquals(2, stats.getTotal());
    }
}
