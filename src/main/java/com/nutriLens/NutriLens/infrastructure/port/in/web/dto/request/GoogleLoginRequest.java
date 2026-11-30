package com.nutriLens.NutriLens.infrastructure.port.in.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record GoogleLoginRequest(
        @Schema(description = "Token de identidad emitido por Google", accessMode = Schema.AccessMode.WRITE_ONLY)
        @NotBlank @Size(max = 8192) String idToken) {
}
