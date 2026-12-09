package cl.marcelapaz.tickets.data;

import cl.marcelapaz.tickets.model.TicketEntity;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TicketJpaRepository extends JpaRepository<TicketEntity, Long> {
    @EntityGraph(attributePaths = "historial")
    Optional<TicketEntity> findByCodigo(String codigo);

    @EntityGraph(attributePaths = "historial")
    @Query("""
        select distinct t from TicketEntity t
        where (cast(:solicitanteCorreo as String) is null or lower(t.solicitanteCorreo) = lower(:solicitanteCorreo))
          and (cast(:asignadoA as String) is null or lower(t.asignadoA) = lower(:asignadoA))
        order by t.creadoEn desc
        """)
    List<TicketEntity> listar(
        @Param("solicitanteCorreo") String solicitanteCorreo,
        @Param("asignadoA") String asignadoA
    );
}
