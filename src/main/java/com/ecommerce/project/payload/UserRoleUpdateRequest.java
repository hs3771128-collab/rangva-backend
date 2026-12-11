package com.ecommerce.project.payload;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class UserRoleUpdateRequest {
    @NotEmpty(message = "Kam az kam ek role select karein")
    private List<String> roles;
}
