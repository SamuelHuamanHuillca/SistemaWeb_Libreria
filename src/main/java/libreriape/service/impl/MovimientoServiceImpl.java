package libreriape.service.impl;

import jakarta.persistence.criteria.Predicate;
import libreriape.entity.Empleado;
import libreriape.entity.Libro;
import libreriape.entity.Movimiento;
import libreriape.repository.EmpleadoRepository;
import libreriape.repository.LibroRepository;
import libreriape.repository.MovimientoRepository;
import libreriape.service.MovimientoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class MovimientoServiceImpl implements MovimientoService {

    @Autowired
    private MovimientoRepository movimientoRepository;

    @Autowired
    private EmpleadoRepository empleadoRepository;

    @Autowired
    private LibroRepository libroRepository;

    @Override
    public List<Movimiento> filtrar(String tipo,
                                    Long usuarioId,
                                    String fechaDesde,
                                    String fechaHasta) {

        LocalDateTime desde = (fechaDesde != null && !fechaDesde.isBlank())
                ? LocalDate.parse(fechaDesde).atStartOfDay()
                : null;
        LocalDateTime hasta = (fechaHasta != null && !fechaHasta.isBlank())
                ? LocalDate.parse(fechaHasta).atTime(LocalTime.MAX)
                : null;

        String tipoFiltro = (tipo != null && !tipo.isBlank()) ? tipo.trim() : null;

        Specification<Movimiento> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (tipoFiltro != null) {
                predicates.add(cb.equal(root.get("tipo"), tipoFiltro));
            }
            if (usuarioId != null) {
                predicates.add(cb.equal(root.get("usuario").get("id"), usuarioId));
            }
            if (desde != null && hasta != null) {
                predicates.add(cb.between(root.get("fecha"), desde, hasta));
            } else if (desde != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("fecha"), desde));
            } else if (hasta != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("fecha"), hasta));
            }

            if (query != null) {
                query.orderBy(cb.desc(root.get("fecha")));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return movimientoRepository.findAll(spec);
    }

    // ─── Movimientos del empleado exclusivos para el ────────────────────────
    @Override
    public List<Movimiento> listarPorEmpleado(Long empleadoId) {
        Empleado empleado = empleadoRepository.findById(empleadoId)
                .orElseThrow(() -> new RuntimeException("Empleado no encontrado"));
        return movimientoRepository.findByUsuarioOrderByFechaDesc(empleado);
    }

    @Override
    public void registrarMovimiento(Long libroId, String tipo,
                                    int cantidad, String observacion,
                                    Long empleadoId) {

        Libro libro = libroRepository.findById(libroId)
                .orElseThrow(() -> new RuntimeException("Libro no encontrado"));

        Empleado empleado = empleadoRepository.findById(empleadoId)
                .orElseThrow(() -> new RuntimeException("Empleado no encontrado"));

        // Validar stock en salida
        if ("SALIDA".equals(tipo) && cantidad > libro.getStock()) {
            throw new RuntimeException("Stock insuficiente. Stock actual: " + libro.getStock());
        }

        // Actualizar stock
        if ("ENTRADA".equals(tipo)) {
            libro.setStock(libro.getStock() + cantidad);
        } else {
            libro.setStock(libro.getStock() - cantidad);
        }

        libroRepository.save(libro);

        Movimiento movimiento = new Movimiento();
        movimiento.setTipo(tipo);
        movimiento.setCantidad(cantidad);
        movimiento.setObservacion(observacion);
        movimiento.setFecha(LocalDateTime.now());
        movimiento.setLibro(libro);
        movimiento.setUsuario(empleado);
        movimientoRepository.save(movimiento);
    }
}