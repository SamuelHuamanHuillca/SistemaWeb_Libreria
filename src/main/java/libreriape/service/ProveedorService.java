package libreriape.service;

import libreriape.entity.Proveedor;
import java.util.List;

public interface ProveedorService {

    List<Proveedor> listarTodos();

    List<Proveedor> listarActivos();

    Proveedor obtenerPorId(Long id);

    void guardar(Proveedor proveedor);

    void toggleEstado(Long id);
}