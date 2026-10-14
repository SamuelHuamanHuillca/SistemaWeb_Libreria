package libreriape.service;

import libreriape.entity.Movimiento;
import java.util.List;

public interface MovimientoService {

    // Admin: filtro combinado
    List<Movimiento> filtrar(String tipo, Long usuarioId,
                             String fechaDesde, String fechaHasta);

    // Empleado: solo sus movimientos
    List<Movimiento> listarPorEmpleado(Long empleadoId);

    // Guardar entrada o salida
    void registrarMovimiento(Long libroId, String tipo,
                             int cantidad, String observacion, Long empleadoId);
}