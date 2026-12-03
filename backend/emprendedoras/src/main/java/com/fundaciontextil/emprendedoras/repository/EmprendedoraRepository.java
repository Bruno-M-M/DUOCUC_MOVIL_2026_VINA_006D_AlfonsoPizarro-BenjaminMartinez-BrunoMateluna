package com.fundaciontextil.emprendedoras.repository;

import com.fundaciontextil.emprendedoras.model.Emprendedora;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface EmprendedoraRepository extends JpaRepository<Emprendedora, Long> {
    boolean existsByUsuarioId(Long usuarioId);
    Optional<Emprendedora> findByUsuarioId(Long usuarioId);
}