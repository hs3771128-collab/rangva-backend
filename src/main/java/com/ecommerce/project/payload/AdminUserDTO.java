package com.ecommerce.project.payload;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/** Safe user row for the Super Admin user directory (no password hash). */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AdminUserDTO {
    private Long userId;
    private String username;
    private String email;
    private List<String> roles = new ArrayList<>();
    private boolean enabled;
    private boolean superAdmin;
    private boolean protectedAccount;
}
