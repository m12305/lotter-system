package com.example.lotterysystem.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class RegisterRequest {

    @NotBlank
    String name;

    @NotBlank
    String email;

    @NotBlank
    String phoneNumber;

    String password = "123456";

    @NotBlank
    String Identity;
}
