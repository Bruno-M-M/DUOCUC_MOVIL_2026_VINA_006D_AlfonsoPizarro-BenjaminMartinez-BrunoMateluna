package com.fundaciontextil.emprendedoras.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

public record SolicitudEmprendedoraRequest(
        @NotBlank String emprendimiento,
        @NotBlank String region,
        @NotBlank String comuna,
        @NotEmpty @Size(min = 1, max = 2) List<String> categorias
) {}