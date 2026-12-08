package com.tutorsync.auth.dto;

import com.tutorsync.auth.entity.AccountStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateUserStatusRequest {

    @NotNull(message = "Account status is required")
    private AccountStatus status;
}
