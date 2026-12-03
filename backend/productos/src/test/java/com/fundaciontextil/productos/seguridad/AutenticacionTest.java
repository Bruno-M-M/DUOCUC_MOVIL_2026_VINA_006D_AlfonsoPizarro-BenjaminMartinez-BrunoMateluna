package com.fundaciontextil.productos.seguridad;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fundaciontextil.productos.error.ApiException;
import com.fundaciontextil.productos.error.CodigoError;
import java.time.Clock;
import org.junit.jupiter.api.Test;

class AutenticacionTest {

    private final JwtService jwt = new JwtService("clave-de-prueba-de-al-menos-32-caracteres", Clock.systemUTC());
    private final Autenticacion autenticacion = new Autenticacion(jwt);

    @Test
    void con_un_token_valido_devuelve_el_usuario() {
        String token = jwt.crear(7L, "CLIENTE");

        assertThat(autenticacion.requerir("Bearer " + token).id()).isEqualTo(7L);
    }

    @Test
    void sin_cabecera_o_sin_Bearer_responde_NO_AUTENTICADO() {
        for (String cabecera : new String[] {null, "", "Basic abc", jwt.crear(7L, "CLIENTE")}) {
            assertThatThrownBy(() -> autenticacion.requerir(cabecera))
                    .isInstanceOf(ApiException.class)
                    .extracting(e -> ((ApiException) e).codigo())
                    .isEqualTo(CodigoError.NO_AUTENTICADO);
        }
    }
}
