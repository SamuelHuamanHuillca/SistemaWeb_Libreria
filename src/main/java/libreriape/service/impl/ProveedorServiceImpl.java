package libreriape.service.impl;

import libreriape.entity.Proveedor;
import libreriape.repository.ProveedorRepository;
import libreriape.service.ProveedorService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProveedorServiceImpl implements ProveedorService {

    @Autowired
    private ProveedorRepository proveedorRepository;

    @Override
    public List<Proveedor> listarTodos() {
        return proveedorRepository.findAll();
    }

    @Override
    public List<Proveedor> listarActivos() {
        return proveedorRepository.findByActivoTrue();
    }

    @Override
    public Proveedor obtenerPorId(Long id) {
        return proveedorRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Proveedor no encontrado"));
    }

    @Override
    public void guardar(Proveedor proveedor) {
        if (proveedor.getId() == null) {
            // Nuevo
            proveedor.setActivo(true);
        } else {
            // Edición
            Proveedor existente = obtenerPorId(proveedor.getId());
            proveedor.setActivo(existente.isActivo());
        }
        proveedorRepository.save(proveedor);
    }

    @Override
    public void toggleEstado(Long id) {
        Proveedor proveedor = obtenerPorId(id);
        proveedor.setActivo(!proveedor.isActivo());
        proveedorRepository.save(proveedor);
    }
}