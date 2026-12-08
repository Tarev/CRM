package com.example.crm.dto;

import com.example.crm.model.user.UserRole;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class UserRequest {

    @NotBlank(message = "Логин не должен быть пустым")
    @Size(max = 50, message = "Логин не длиннее 50 символов")
    @Pattern(regexp = "[^:\\p{Cntrl}]*", message = "Логин не должен содержать двоеточие или управляющие символы")
    private String login;

    @NotBlank(message = "ФИО не должно быть пустым")
    @Size(max = 255, message = "ФИО не длиннее 255 символов")
    private String fullName;

    @NotNull(message = "Нужно указать роль (ADMIN, MANAGER, CUSTOMER)")
    private UserRole role;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String password;

    /** Только для роли CUSTOMER: id клиента, к которому привязан аккаунт. */
    private Long clientId;
}
