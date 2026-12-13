package com.fundaciontextil.emprendedoras.service;

import com.fundaciontextil.emprendedoras.error.ApiException;
import com.fundaciontextil.emprendedoras.error.CodigoError;
import com.fundaciontextil.emprendedoras.model.*;
import com.fundaciontextil.emprendedoras.repository.*;
import com.fundaciontextil.emprendedoras.seguridad.UsuarioAutenticado;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

@Service
public class EmprendedoraService {

    // Copia exactamente los valores de CATEGORIAS_SERVICIO de Territorio.kt
    private static final Set<String> CATEGORIAS_VALIDAS = Set.of(
            "Venta de segunda mano",
            "Arriendo de textiles",
            "Reparación y arreglos",
            "Supra reciclaje",
            "Confección con retazos",
            "Teñido natural",
            "Talleres y capacitación"
    );

    private final EmprendedoraRepository emprendedoraRepo;
    private final UsuarioVistaRepository usuarioRepo;
    private final ProductoVistaRepository productoRepo;

    public EmprendedoraService(
            EmprendedoraRepository emprendedoraRepo,
            UsuarioVistaRepository usuarioRepo,
            ProductoVistaRepository productoRepo
    ) {
        this.emprendedoraRepo = emprendedoraRepo;
        this.usuarioRepo = usuarioRepo;
        this.productoRepo = productoRepo;
    }

    public List<EmprendedoraResponse> listar(String region, String comuna, String servicio) {
        return emprendedoraRepo.findAll().stream()
                .filter(e -> region == null || region.isBlank() || region.equalsIgnoreCase(e.getRegion()))
                .filter(e -> comuna == null || comuna.isBlank() || comuna.equalsIgnoreCase(e.getComuna()))
                .filter(e -> servicio == null || servicio.isBlank() ||
                        (e.getCategorias() != null && e.getCategorias().contains(servicio)))
                .map(this::mapearSiValidada)
                .filter(java.util.Objects::nonNull)
                .toList();
    }

    public EmprendedoraResponse obtenerPorId(Long id) {
        Emprendedora emp = emprendedoraRepo.findById(id)
                .orElseThrow(() -> new ApiException(CodigoError.NO_ENCONTRADO));

        EmprendedoraResponse respuesta = mapearSiValidada(emp);
        if (respuesta == null) {
            throw new ApiException(CodigoError.NO_ENCONTRADO);
        }
        return respuesta;
    }

    public List<ProductoResponse> listarProductos(Long emprendedoraId) {
        // Verifica que exista y esté validada (si no, lanza 404 NO_ENCONTRADO)
        obtenerPorId(emprendedoraId);

        return productoRepo.findByEmprendedoraId(emprendedoraId).stream()
                .map(p -> new ProductoResponse(
                        p.getId(), p.getEmprendedoraId(), p.getNombre(),
                        p.getDescripcion(), p.getPrecio(), p.getFotoArchivo()
                ))
                .toList();
    }

    public EmprendedoraResponse crearSolicitud(UsuarioAutenticado auth, SolicitudEmprendedoraRequest req) {
        if (!"EMPRENDEDORA".equals(auth.rol())) {
            throw new ApiException(CodigoError.PROHIBIDO);
        }
        if (emprendedoraRepo.existsByUsuarioId(auth.id())) {
            throw new ApiException(CodigoError.YA_TIENE_FICHA);
        }
        if (req.categorias() == null || req.categorias().isEmpty() || req.categorias().size() > 2
                || !CATEGORIAS_VALIDAS.containsAll(req.categorias())) {
            throw new ApiException(CodigoError.DATOS_INVALIDOS);
        }

        UsuarioVista usuario = usuarioRepo.findById(auth.id())
                .orElseThrow(() -> new ApiException(CodigoError.NO_ENCONTRADO));

        Emprendedora nueva = new Emprendedora();
        nueva.setUsuarioId(auth.id());
        nueva.setEmprendimiento(req.emprendimiento().trim());
        nueva.setRegion(req.region().trim());
        nueva.setComuna(req.comuna().trim());
        nueva.setCategorias(List.copyOf(req.categorias()));

        Emprendedora guardada = emprendedoraRepo.save(nueva);
        return new EmprendedoraResponse(
                guardada.getId(), usuario.getNombre(), guardada.getEmprendimiento(),
                guardada.getRegion(), guardada.getComuna(), guardada.getCategorias()
        );
    }

    private EmprendedoraResponse mapearSiValidada(Emprendedora e) {
        return usuarioRepo.findById(e.getUsuarioId())
                .filter(u -> "VALIDADA".equals(u.getEstado()))
                .map(u -> new EmprendedoraResponse(
                        e.getId(), u.getNombre(), e.getEmprendimiento(),
                        e.getRegion(), e.getComuna(), e.getCategorias()
                ))
                .orElse(null);
    }
}