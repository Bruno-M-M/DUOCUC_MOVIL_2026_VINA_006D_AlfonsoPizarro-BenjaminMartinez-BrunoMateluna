package com.fundaciontextil.usuarios.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

class UsuarioServiceTest {

    private static final String RUT = "12.345.678-5";
    private static final String CLAVE = "telar2030";

    private final UsuarioRepository usuarios = mock(UsuarioRepository.class);
    private final JwtService jwt = mock(JwtService.class);
    private final UsuarioService servicio = new UsuarioService(usuarios, jwt);

    @BeforeEach
    void preparar() {
        when(usuarios.save(any(Usuario.class))).thenAnswer(invocacion -> invocacion.getArgument(0));
        when(jwt.crear(any(), anyString())).thenReturn("token-de-prueba");
    }

    @Test
    void registrar_una_clienta_la_deja_VALIDADA_y_devuelve_el_token() {
        SesionResponse sesion = servicio.registrar(registro(" Camila@Ejemplo.cl ", Rol.CLIENTE));

        assertThat(sesion.token()).isEqualTo("token-de-prueba");
        assertThat(sesion.usuario().correo()).isEqualTo("camila@ejemplo.cl");
        assertThat(sesion.usuario().estado()).isEqualTo(Estado.VALIDADA);
        assertThat(sesion.usuario().rol()).isEqualTo(Rol.CLIENTE);
    }

    @Test
    void registrar_una_emprendedora_la_deja_PENDIENTE() {
        SesionResponse sesion = servicio.registrar(registro("maria@ejemplo.cl", Rol.EMPRENDEDORA));

        assertThat(sesion.usuario().estado()).isEqualTo(Estado.PENDIENTE);
    }

    @Test
    void la_clave_y_el_rut_se_guardan_con_hash() {
        servicio.registrar(registro("camila@ejemplo.cl", Rol.CLIENTE));

        ArgumentCaptor<Usuario> guardado = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarios).save(guardado.capture());
        Usuario usuario = guardado.getValue();
        assertThat(usuario.getClaveHash()).isNotEqualTo(CLAVE);
        assertThat(Hasheador.claveCoincide(CLAVE, usuario.getSal(), usuario.getClaveHash())).isTrue();
        assertThat(usuario.getRutHash()).isEqualTo(Hasheador.hashRut("123456785"));
    }

    @Test
    void un_correo_ya_registrado_responde_CORREO_YA_REGISTRADO() {
        when(usuarios.existsByCorreo("camila@ejemplo.cl")).thenReturn(true);

        assertCodigo(() -> servicio.registrar(registro("camila@ejemplo.cl", Rol.CLIENTE)), CodigoError.CORREO_YA_REGISTRADO);
        verify(usuarios, never()).save(any());
    }

    @Test
    void un_rut_ya_registrado_responde_RUT_YA_REGISTRADO() {
        when(usuarios.existsByRutHash(Hasheador.hashRut(RUT))).thenReturn(true);

        assertCodigo(() -> servicio.registrar(registro("otra@ejemplo.cl", Rol.CLIENTE)), CodigoError.RUT_YA_REGISTRADO);
    }

    @Test
    void datos_invalidos_responden_DATOS_INVALIDOS() {
        assertCodigo(() -> servicio.registrar(new RegistroRequest("Camila", "camila@ejemplo.cl", "12.345.678-4", CLAVE, Rol.CLIENTE)), CodigoError.DATOS_INVALIDOS);
        assertCodigo(() -> servicio.registrar(new RegistroRequest("Camila", "camila@ejemplo.cl", RUT, "solotexto", Rol.CLIENTE)), CodigoError.DATOS_INVALIDOS);
        assertCodigo(() -> servicio.registrar(new RegistroRequest("Camila", "camila@ejemplo.cl", RUT, "abc12", Rol.CLIENTE)), CodigoError.DATOS_INVALIDOS);
        assertCodigo(() -> servicio.registrar(new RegistroRequest("Camila", "sin-arroba.cl", RUT, CLAVE, Rol.CLIENTE)), CodigoError.DATOS_INVALIDOS);
        verify(usuarios, never()).save(any());
    }

    @Test
    void no_se_puede_registrar_una_administradora() {
        assertCodigo(() -> servicio.registrar(registro("admin@ejemplo.cl", Rol.ADMINISTRADORA)), CodigoError.DATOS_INVALIDOS);
    }

    @Test
    void iniciar_sesion_con_la_clave_correcta_devuelve_el_token() {
        Usuario usuario = usuarioGuardado(5L, Estado.VALIDADA);
        when(usuarios.findByCorreo("camila@ejemplo.cl")).thenReturn(Optional.of(usuario));

        SesionResponse sesion = servicio.iniciarSesion(new SesionRequest(" CAMILA@ejemplo.cl", CLAVE));

        assertThat(sesion.usuario().id()).isEqualTo(5L);
        assertThat(sesion.token()).isEqualTo("token-de-prueba");
    }

    @Test
    void clave_incorrecta_o_correo_inexistente_responden_CREDENCIALES_INCORRECTAS() {
        when(usuarios.findByCorreo("camila@ejemplo.cl")).thenReturn(Optional.of(usuarioGuardado(5L, Estado.VALIDADA)));
        when(usuarios.findByCorreo("nadie@ejemplo.cl")).thenReturn(Optional.empty());

        assertCodigo(() -> servicio.iniciarSesion(new SesionRequest("camila@ejemplo.cl", "otra-clave1")), CodigoError.CREDENCIALES_INCORRECTAS);
        assertCodigo(() -> servicio.iniciarSesion(new SesionRequest("nadie@ejemplo.cl", CLAVE)), CodigoError.CREDENCIALES_INCORRECTAS);
    }

    @Test
    void una_cuenta_dada_de_baja_o_suspendida_no_puede_entrar() {
        when(usuarios.findByCorreo("baja@ejemplo.cl")).thenReturn(Optional.of(usuarioGuardado(6L, Estado.DADA_DE_BAJA)));
        when(usuarios.findByCorreo("suspendida@ejemplo.cl")).thenReturn(Optional.of(usuarioGuardado(7L, Estado.SUSPENDIDA)));

        assertCodigo(() -> servicio.iniciarSesion(new SesionRequest("baja@ejemplo.cl", CLAVE)), CodigoError.CUENTA_DADA_DE_BAJA);
        assertCodigo(() -> servicio.iniciarSesion(new SesionRequest("suspendida@ejemplo.cl", CLAVE)), CodigoError.CUENTA_DADA_DE_BAJA);
    }

    @Test
    void una_emprendedora_pendiente_si_puede_entrar() {
        when(usuarios.findByCorreo("maria@ejemplo.cl")).thenReturn(Optional.of(usuarioGuardado(8L, Estado.PENDIENTE)));

        assertThat(servicio.iniciarSesion(new SesionRequest("maria@ejemplo.cl", CLAVE)).usuario().estado()).isEqualTo(Estado.PENDIENTE);
    }

    @Test
    void cada_usuario_solo_ve_su_propio_perfil() {
        when(usuarios.findById(5L)).thenReturn(Optional.of(usuarioGuardado(5L, Estado.VALIDADA)));

        assertThat(servicio.obtener(5L, new UsuarioAutenticado(5L, "CLIENTE")).id()).isEqualTo(5L);
        assertCodigo(() -> servicio.obtener(5L, new UsuarioAutenticado(9L, "CLIENTE")), CodigoError.PROHIBIDO);
    }

    @Test
    void un_perfil_que_no_existe_responde_NO_ENCONTRADO() {
        when(usuarios.findById(anyLong())).thenReturn(Optional.empty());

        assertCodigo(() -> servicio.obtener(5L, new UsuarioAutenticado(5L, "CLIENTE")), CodigoError.NO_ENCONTRADO);
    }

    @Test
    void actualizar_el_perfil_guarda_los_cambios_y_limpia_los_vacios() {
        when(usuarios.findById(5L)).thenReturn(Optional.of(usuarioGuardado(5L, Estado.VALIDADA)));

        UsuarioResponse perfil = servicio.actualizarPerfil(
                5L, new UsuarioAutenticado(5L, "CLIENTE"), new PerfilRequest(" Camila Rojas ", "+56912345678", "Valparaíso", " "));

        assertThat(perfil.nombre()).isEqualTo("Camila Rojas");
        assertThat(perfil.telefono()).isEqualTo("+56912345678");
        assertThat(perfil.region()).isEqualTo("Valparaíso");
        assertThat(perfil.comuna()).isNull();
    }

    @Test
    void no_se_puede_editar_el_perfil_de_otra_persona() {
        assertCodigo(
                () -> servicio.actualizarPerfil(5L, new UsuarioAutenticado(9L, "CLIENTE"), new PerfilRequest("Otra", null, null, null)),
                CodigoError.PROHIBIDO);
        verify(usuarios, never()).save(any());
    }

    @Test
    void recuperar_clave_acepta_cualquier_correo_valido_y_rechaza_uno_mal_formado() {
        servicio.recuperarClave(new RecuperarClaveRequest("nadie@ejemplo.cl"));

        assertCodigo(() -> servicio.recuperarClave(new RecuperarClaveRequest("nadie")), CodigoError.DATOS_INVALIDOS);
        verify(usuarios, never()).findByCorreo(anyString());
    }

    private static RegistroRequest registro(String correo, Rol rol) {
        return new RegistroRequest("Camila Rojas", correo, RUT, CLAVE, rol);
    }

    private static Usuario usuarioGuardado(Long id, Estado estado) {
        String sal = Hasheador.generarSal();
        Usuario usuario = new Usuario("Camila Rojas", "camila@ejemplo.cl", Hasheador.hashRut(RUT), Hasheador.hashClave(CLAVE, sal), sal, Rol.CLIENTE, estado);
        ReflectionTestUtils.setField(usuario, "id", id);
        return usuario;
    }

    private static void assertCodigo(Runnable accion, CodigoError esperado) {
        assertThatThrownBy(accion::run)
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).codigo())
                .isEqualTo(esperado);
    }
}
