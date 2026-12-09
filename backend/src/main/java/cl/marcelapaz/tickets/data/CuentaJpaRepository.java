package cl.marcelapaz.tickets.data;

import cl.marcelapaz.tickets.model.CuentaEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface CuentaJpaRepository extends JpaRepository<CuentaEntity, String> {
    boolean existsByAdministradorInicial(String valor);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CuentaEntity c where c.correo = :correo")
    Optional<CuentaEntity> buscarParaActualizar(@Param("correo") String correo);
}
