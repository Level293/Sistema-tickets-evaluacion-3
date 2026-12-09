package cl.marcelapaz.tickets.data;

import cl.marcelapaz.tickets.model.SesionCuentaEntity;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;
import java.util.Optional;

public interface SesionCuentaJpaRepository extends JpaRepository<SesionCuentaEntity, String> {
    @EntityGraph(attributePaths = "cuenta")
    Optional<SesionCuentaEntity> findByTokenHashAndVenceEnAfter(String tokenHash, Instant fecha);

    void deleteByCuentaCorreo(String correo);
    void deleteByCuentaCorreoAndVenceEnBefore(String correo, Instant fecha);
}
