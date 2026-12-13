package com.fundaciontextil.usuarios.repository;

import com.fundaciontextil.usuarios.model.EmprendedoraVista;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmprendedoraVistaRepository extends JpaRepository<EmprendedoraVista, Long> {

    Optional<EmprendedoraVista> findByUsuarioId(Long usuarioId);
}
