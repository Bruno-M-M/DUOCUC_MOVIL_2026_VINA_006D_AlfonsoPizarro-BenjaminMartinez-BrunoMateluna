package com.fundaciontextil.usuarios.service;

import com.fundaciontextil.usuarios.error.ApiException;
import com.fundaciontextil.usuarios.error.CodigoError;
import com.fundaciontextil.usuarios.model.Estado;
import com.fundaciontextil.usuarios.model.PerfilRequest;
import com.fundaciontextil.usuarios.model.RecuperarClaveRequest;
import com.fundaciontextil.usuarios.model.RegistroRequest;
import com.fundaciontextil.usuarios.model.Rol;
import com.fundaciontextil.usuarios.model.SesionRequest;
import com.fundaciontextil.usuarios.model.SesionResponse;
import com.fundaciontextil.usuarios.model.Usuario;
import com.fundaciontextil.usuarios.model.UsuarioResponse;
import com.fundaciontextil.usuarios.repository.UsuarioRepository;
import com.fundaciontextil.usuarios.seguridad.JwtService;
import com.fundaciontextil.usuarios.seguridad.UsuarioAutenticado;
import java.util.Locale;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UsuarioService {

    private static final Pattern FORMATO_CORREO = Pattern.compile("^[a-z0-9._%+-]+@[a-z0-9.-]+\\.[a-z]{2,}$");
    private static final int LARGO_MINIMO_CLAVE = 8;
    private static final String SAL_SIN_CUENTA = Hasheador.generarSal();
    private static final String HASH_SIN_CUENTA = Hasheador.hashClave("sin-cuenta", SAL_SIN_CUENTA);

    private final UsuarioRepository usuarios;
    private final JwtService jwt;

    public UsuarioService(UsuarioRepository usuarios, JwtService jwt) {
        this.usuarios = usuarios;
        this.jwt = jwt;
    }

    @Transactional
    public SesionResponse registrar(RegistroRequest datos) {
        String correo = normalizarCorreo(datos.correo());
        if (datos.rol() == Rol.ADMINISTRADORA || !Rut.esValido(datos.rut()) || !claveSegura(datos.clave())) {
            throw new ApiException(CodigoError.DATOS_INVALIDOS);
        }
        if (usuarios.existsByCorreo(correo)) {
            throw new ApiException(CodigoError.CORREO_YA_REGISTRADO);
        }
        String rutHash = Hasheador.hashRut(datos.rut());
        if (usuarios.existsByRutHash(rutHash)) {
            throw new ApiException(CodigoError.RUT_YA_REGISTRADO);
        }
        String sal = Hasheador.generarSal();
        Estado estado = datos.rol() == Rol.EMPRENDEDORA ? Estado.PENDIENTE : Estado.VALIDADA;
        Usuario nuevo = new Usuario(
                datos.nombre().trim(), correo, rutHash, Hasheador.hashClave(datos.clave(), sal), sal, datos.rol(), estado);
        return sesionDe(usuarios.save(nuevo));
    }

    @Transactional(readOnly = true)
    public SesionResponse iniciarSesion(SesionRequest datos) {
        Usuario usuario = usuarios.findByCorreo(normalizarSinValidar(datos.correo())).orElse(null);
        if (usuario == null) {
            Hasheador.claveCoincide(datos.clave(), SAL_SIN_CUENTA, HASH_SIN_CUENTA);
            throw new ApiException(CodigoError.CREDENCIALES_INCORRECTAS);
        }
        if (!Hasheador.claveCoincide(datos.clave(), usuario.getSal(), usuario.getClaveHash())) {
            throw new ApiException(CodigoError.CREDENCIALES_INCORRECTAS);
        }
        if (usuario.getEstado().bloqueaElIngreso()) {
            throw new ApiException(CodigoError.CUENTA_DADA_DE_BAJA);
        }
        return sesionDe(usuario);
    }

    @Transactional(readOnly = true)
    public UsuarioResponse obtener(Long id, UsuarioAutenticado solicitante) {
        exigirQueSeaElMismo(id, solicitante);
        return UsuarioResponse.de(buscar(id));
    }

    @Transactional
    public UsuarioResponse actualizarPerfil(Long id, UsuarioAutenticado solicitante, PerfilRequest datos) {
        exigirQueSeaElMismo(id, solicitante);
        Usuario usuario = buscar(id);
        usuario.actualizarPerfil(datos.nombre().trim(), vacioANulo(datos.telefono()), vacioANulo(datos.region()), vacioANulo(datos.comuna()));
        return UsuarioResponse.de(usuarios.save(usuario));
    }

    public void recuperarClave(RecuperarClaveRequest datos) {
        normalizarCorreo(datos.correo());
    }

    private SesionResponse sesionDe(Usuario usuario) {
        return new SesionResponse(UsuarioResponse.de(usuario), jwt.crear(usuario.getId(), usuario.getRol().name()));
    }

    private Usuario buscar(Long id) {
        return usuarios.findById(id).orElseThrow(() -> new ApiException(CodigoError.NO_ENCONTRADO));
    }

    private static void exigirQueSeaElMismo(Long id, UsuarioAutenticado solicitante) {
        if (!id.equals(solicitante.id())) {
            throw new ApiException(CodigoError.PROHIBIDO);
        }
    }

    private static String normalizarCorreo(String correo) {
        String normalizado = normalizarSinValidar(correo);
        if (!FORMATO_CORREO.matcher(normalizado).matches()) {
            throw new ApiException(CodigoError.DATOS_INVALIDOS);
        }
        return normalizado;
    }

    private static String normalizarSinValidar(String correo) {
        return correo.trim().toLowerCase(Locale.ROOT);
    }

    private static boolean claveSegura(String clave) {
        return clave.length() >= LARGO_MINIMO_CLAVE
                && clave.chars().anyMatch(Character::isLetter)
                && clave.chars().anyMatch(Character::isDigit);
    }

    private static String vacioANulo(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }
}
