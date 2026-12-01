package com.duoc.visionsync.model.dto;

import com.duoc.visionsync.model.enums.Rol;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

public class UsuarioDto {

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class Request {
        @NotBlank
        @Size(max = 100)
        private String nombre;

        @Email @NotBlank
        private String email;

        @Size(min = 8)
        private String password; // solo para POST

        private Rol rol; // solo para ADMINISTRADOR
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class Response {
        private Long id;
        private String nombre;
        private String email;
        private String rol;
        private Long pacienteId;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class MeResponse {
        private Long id;
        private String nombre;
        private String email;
        private String rol;
        private Long pacienteId;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class PasswordRequest {
        @NotBlank
        private String actual;

        @NotBlank
        @Size(min = 8)
        private String nueva;
    }
}