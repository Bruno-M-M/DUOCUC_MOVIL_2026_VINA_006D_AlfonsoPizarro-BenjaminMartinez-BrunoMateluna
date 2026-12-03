package com.fundaciontextil.productos.seguridad;

import com.fundaciontextil.productos.error.ApiException;
import com.fundaciontextil.productos.error.CodigoError;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    static final Duration DURACION = Duration.ofHours(24);
    private static final int LARGO_MINIMO_SECRETO = 32;

    private final SecretKey clave;
    private final Clock reloj;

    public JwtService(@Value("${jwt.secreto}") String secreto, Clock reloj) {
        byte[] bytes = secreto.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < LARGO_MINIMO_SECRETO) {
            throw new IllegalStateException("JWT_SECRETO debe tener al menos " + LARGO_MINIMO_SECRETO + " caracteres");
        }
        this.clave = Keys.hmacShaKeyFor(bytes);
        this.reloj = reloj;
    }

    public String crear(Long usuarioId, String rol) {
        Instant ahora = reloj.instant();
        return Jwts.builder()
                .subject(usuarioId.toString())
                .claim("rol", rol)
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plus(DURACION)))
                .signWith(clave, Jwts.SIG.HS256)
                .compact();
    }

    public UsuarioAutenticado validar(String token) {
        try {
            Claims datos = Jwts.parser()
                    .verifyWith(clave)
                    .clock(() -> Date.from(reloj.instant()))
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            return new UsuarioAutenticado(Long.valueOf(datos.getSubject()), datos.get("rol", String.class));
        } catch (JwtException | IllegalArgumentException e) {
            throw new ApiException(CodigoError.NO_AUTENTICADO);
        }
    }
}
