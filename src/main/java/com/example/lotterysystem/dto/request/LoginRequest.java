package com.example.lotterysystem.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LoginRequest {
    @NotBlank
    String loginName;

    String loginPassword;

    String loginValCode;

    String identity;

}
