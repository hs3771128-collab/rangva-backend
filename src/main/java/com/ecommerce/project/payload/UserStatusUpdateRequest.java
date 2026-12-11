package com.ecommerce.project.payload;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UserStatusUpdateRequest {
    @NotNull(message = "Enabled value required")
    private Boolean enabled;
}
