package com.fundaciontextil.usuarios.repository;

import com.fundaciontextil.usuarios.model.Mensaje;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface MensajeRepository extends JpaRepository<Mensaje, Long> {

    List<Mensaje> findByConversacionIdAndIdGreaterThanOrderByIdAsc(Long conversacionId, Long despuesDe);

    Optional<Mensaje> findFirstByConversacionIdOrderByIdDesc(Long conversacionId);

    long countByConversacionIdAndAutorIdNotAndLeidoFalse(Long conversacionId, Long autorId);

    @Modifying
    @Query("update Mensaje m set m.leido = true where m.conversacionId = :conversacionId and m.autorId <> :lector and m.leido = false")
    int marcarLeidos(Long conversacionId, Long lector);
}
