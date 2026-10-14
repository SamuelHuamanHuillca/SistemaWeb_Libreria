package libreriape.repository;


import libreriape.entity.Movimiento;
import libreriape.entity.Empleado;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;


public interface MovimientoRepository extends JpaRepository<Movimiento, Long> {


    List<Movimiento> findByUsuarioOrderByFechaDesc(Empleado usuario);


    @Query("""
        SELECT m FROM Movimiento m
        WHERE (:tipo IS NULL OR m.tipo = :tipo)
        AND (:usuario IS NULL OR m.usuario = :usuario)
        AND (
            (:desde IS NULL OR :hasta IS NULL)
            OR m.fecha BETWEEN :desde AND :hasta 
        )
        ORDER BY m.fecha DESC
    """)
    List<Movimiento> filtrarMovimientos(
            @Param("tipo") String tipo,
            @Param("usuario") Empleado usuario,
            @Param("desde") LocalDateTime desde,
            @Param("hasta") LocalDateTime hasta
    );

    // Trae los movimientos del año actual
    @Query("SELECT m FROM Movimiento m WHERE YEAR(m.fecha) = YEAR(CURRENT_DATE)")
    List<Movimiento> findMovimientosAnioActual();

}