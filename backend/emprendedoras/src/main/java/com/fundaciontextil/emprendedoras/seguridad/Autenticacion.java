package com.fundaciontextil.emprendedoras.seguridad;

import com.fundaciontextil.emprendedoras.error.ApiException;
import com.fundaciontextil.emprendedoras.error.CodigoError;
import org.springframework.stereotype.Component;

@Component
public class Autenticacion {

    private static final String PREFIJO = "Bearer ";

    private final JwtService jwt;

    public Autenticacion(JwtService jwt) {
        this.jwt = jwt;
    }

    public UsuarioAutenticado requerir(String cabeceraAuthorization) {
        if (cabeceraAuthorization == null || !cabeceraAuthorization.startsWith(PREFIJO)) {
            throw new ApiException(CodigoError.NO_AUTENTICADO);
        }
        return jwt.validar(cabeceraAuthorization.substring(PREFIJO.length()).trim());
    }
}
