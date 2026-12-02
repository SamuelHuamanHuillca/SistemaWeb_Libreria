package libreriape.repository;

import libreriape.entity.Movimiento;
import libreriape.entity.Usuario;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.lang.Nullable;

import java.util.List;

public interface MovimientoRepository extends JpaRepository<Movimiento, Long>, JpaSpecificationExecutor<Movimiento> {

    @EntityGraph(attributePaths = {"libro", "libro.categoria", "usuario"})
    List<Movimiento> findByUsuarioOrderByFechaDesc(Usuario usuario);

    @Override
    @EntityGraph(attributePaths = {"libro", "libro.categoria", "usuario"})
    List<Movimiento> findAll(@Nullable Specification<Movimiento> spec);

    // Trae los movimientos del año actual con su usuario en una sola consulta
    @EntityGraph(attributePaths = {"usuario"})
    @Query("SELECT m FROM Movimiento m WHERE YEAR(m.fecha) = YEAR(CURRENT_DATE)")
    List<Movimiento> findMovimientosAnioActual();
}