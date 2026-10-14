package libreriape.repository;

import libreriape.entity.Libro;
import libreriape.entity.Categoria;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface LibroRepository extends JpaRepository<Libro, Long> {

    // Para el empleado:  libros activos con categoría activa
    List<Libro> findByActivoTrueAndCategoriaActivoTrue();

    // Para calcular cantidadLibros por categoría
    long countByCategoria(Categoria categoria);


}