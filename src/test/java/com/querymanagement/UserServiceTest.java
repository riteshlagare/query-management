package com.querymanagement;

import com.querymanagement.dto.UserRegistrationDto;
import com.querymanagement.exception.EmailAlreadyExistsException;
import com.querymanagement.model.User;
import com.querymanagement.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class UserServiceTest {

    @Autowired
    private UserService userService;

    private UserRegistrationDto dto(String email) {
        UserRegistrationDto dto = new UserRegistrationDto();
        dto.setFirstName("Ritesh");
        dto.setLastName("Lagare");
        dto.setEmail(email);
        dto.setPassword("secret123");
        return dto;
    }

    @Test
    void registerHashesPasswordLowercasesEmailAndAssignsUserRole() {
        User user = userService.registerNewUser(dto("  Ritesh@Example.COM "));

        assertEquals("ritesh@example.com", user.getEmail());
        assertNotEquals("secret123", user.getPassword());
        assertTrue(user.getPassword().startsWith("$2"), "expected a BCrypt hash");
        assertFalse(user.isAdmin());
        assertTrue(user.isEnabled());
    }

    @Test
    void duplicateEmailIsRejectedEvenWithDifferentCase() {
        userService.registerNewUser(dto("dup@example.com"));
        assertThrows(EmailAlreadyExistsException.class,
                () -> userService.registerNewUser(dto("DUP@example.com")));
    }

    @Test
    void adminCannotDisableOwnAccount() {
        User admin = userService.getByEmail("admin@example.com");
        assertTrue(admin.isAdmin());
        assertThrows(IllegalArgumentException.class,
                () -> userService.toggleUserStatus(admin.getId(), "admin@example.com"));
    }

    @Test
    void toggleDisablesAnotherUser() {
        User user = userService.registerNewUser(dto("toggle@example.com"));
        userService.toggleUserStatus(user.getId(), "admin@example.com");
        assertFalse(userService.getById(user.getId()).isEnabled());
    }
}
