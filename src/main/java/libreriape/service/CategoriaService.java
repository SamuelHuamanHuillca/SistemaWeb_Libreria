package libreriape.service;

import libreriape.entity.Categoria;
import java.util.List;

public interface CategoriaService {

    List<Categoria> listarTodas();

    List<Categoria> listarActivas();

    Categoria obtenerPorId(Long id);

    void guardar(Categoria categoria);

    void toggleEstado(Long id);
}