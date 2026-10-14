package libreriape.service.impl;

import libreriape.entity.Empleado;
import libreriape.entity.Libro;
import libreriape.entity.Movimiento;
import libreriape.repository.EmpleadoRepository;
import libreriape.repository.LibroRepository;
import libreriape.repository.MovimientoRepository;
import libreriape.service.MovimientoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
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

        LocalDateTime desde = null;
        LocalDateTime hasta = null;

        if (fechaDesde != null && !fechaDesde.isBlank()
                && fechaHasta != null && !fechaHasta.isBlank()) {

            desde = LocalDate.parse(fechaDesde).atStartOfDay();
            hasta = LocalDate.parse(fechaHasta).atTime(LocalTime.MAX);
        }

        Empleado empleado = null;

        if (usuarioId != null) {
            empleado = empleadoRepository.findById(usuarioId)
                    .orElse(null);
        }

        // Envía los filtros al repositorio.
        return movimientoRepository.filtrarMovimientos(

                (tipo == null || tipo.isBlank()) ? null : tipo,

                empleado,
                desde,
                hasta
        );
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