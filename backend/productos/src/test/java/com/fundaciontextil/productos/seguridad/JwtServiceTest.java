package com.fundaciontextil.productos.seguridad;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fundaciontextil.productos.error.ApiException;
import com.fundaciontextil.productos.error.CodigoError;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String SECRETO = "clave-de-prueba-de-al-menos-32-caracteres";
    private static final Instant AHORA = Instant.parse("2026-12-01T12:00:00Z");

    private final JwtService jwt = new JwtService(SECRETO, Clock.fixed(AHORA, ZoneOffset.UTC));

    @Test
    void un_token_creado_se_valida_con_el_id_y_el_rol() {
        UsuarioAutenticado usuario = jwt.validar(jwt.crear(12L, "EMPRENDEDORA"));

        assertThat(usuario.id()).isEqualTo(12L);
        assertThat(usuario.rol()).isEqualTo("EMPRENDEDORA");
    }

    @Test
    void un_token_vencido_responde_NO_AUTENTICADO() {
        String token = jwt.crear(12L, "CLIENTE");
        JwtService despues = new JwtService(SECRETO, Clock.fixed(AHORA.plus(JwtService.DURACION).plusSeconds(1), ZoneOffset.UTC));

        assertThatThrownBy(() -> despues.validar(token))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).codigo())
                .isEqualTo(CodigoError.NO_AUTENTICADO);
    }

    @Test
    void un_token_firmado_con_otra_clave_no_se_acepta() {
        JwtService otro = new JwtService("otra-clave-distinta-de-al-menos-32-caracteres", Clock.fixed(AHORA, ZoneOffset.UTC));

        assertThatThrownBy(() -> jwt.validar(otro.crear(12L, "CLIENTE")))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).codigo())
                .isEqualTo(CodigoError.NO_AUTENTICADO);
    }

    @Test
    void un_token_modificado_o_basura_no_se_acepta() {
        String token = jwt.crear(12L, "CLIENTE");

        assertThatThrownBy(() -> jwt.validar(token + "x")).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> jwt.validar("no-es-un-token")).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> jwt.validar("")).isInstanceOf(ApiException.class);
    }

    @Test
    void un_secreto_corto_detiene_el_arranque() {
        assertThatThrownBy(() -> new JwtService("corto", Clock.systemUTC()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT_SECRETO");
    }
}
