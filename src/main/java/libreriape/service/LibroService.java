package libreriape.service;

import libreriape.entity.Libro;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;

public interface LibroService {

    List<Libro> listarTodos();

    List<Libro> listarActivosConCategoriaActiva();

    Libro obtenerPorId(Long id);

    void guardar(Libro libro, MultipartFile archivoImagen);

    void toggleEstado(Long id);
}