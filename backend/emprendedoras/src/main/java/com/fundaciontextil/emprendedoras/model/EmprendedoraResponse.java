package com.fundaciontextil.emprendedoras.model;

import java.util.List;

public record EmprendedoraResponse(
        Long id,
        String nombre,
        String emprendimiento,
        String region,
        String comuna,
        List<String> categorias
) {}