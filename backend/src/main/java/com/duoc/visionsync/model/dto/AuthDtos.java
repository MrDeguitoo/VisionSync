package com.duoc.visionsync.model.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.*;

public class AuthDtos {

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class LoginRequest {
        @Email @NotBlank
        private String email;

        @NotBlank
        private String password;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class LoginResponse {
        private String token;
        private String rol;
        private String nombre;
        private Long pacienteId;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class RegistroRequest {
        @NotBlank
        @Size(min = 2, max = 100)
        private String nombre;

        @Email @NotBlank
        private String email;

        @NotBlank
        @Pattern(regexp = "^\\d{7,8}-[\\dkK]$", message = "RUT inválido. Formato: 12345678-9")
        private String rut;

        @NotBlank
        @Size(min = 8)
        private String password;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class RecuperarRequest {
        @Email @NotBlank
        private String email;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class RecuperarResponse {
        private String codigo;
        private int expiracionMinutos;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class RestablecerRequest {
        @Email @NotBlank
        private String email;

        @NotBlank
        @Pattern(regexp = "^\\d{6}$", message = "Código debe ser de 6 dígitos")
        private String codigo;

        @NotBlank
        @Size(min = 8)
        private String nuevaPassword;
    }
}