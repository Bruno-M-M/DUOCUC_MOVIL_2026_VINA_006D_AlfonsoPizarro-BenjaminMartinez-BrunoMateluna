package com.fundaciontextil.usuarios.repository;

import com.fundaciontextil.usuarios.model.Conversacion;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConversacionRepository extends JpaRepository<Conversacion, Long> {

    Optional<Conversacion> findByClienteIdAndEmprendedoraId(Long clienteId, Long emprendedoraId);

    List<Conversacion> findByClienteIdOrEmprendedoraId(Long clienteId, Long emprendedoraId);
}
