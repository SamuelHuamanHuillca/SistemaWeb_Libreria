package libreriape.service.impl;

import libreriape.entity.Categoria;
import libreriape.repository.CategoriaRepository;
import libreriape.repository.LibroRepository;
import libreriape.service.CategoriaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CategoriaServiceImpl implements CategoriaService {

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private LibroRepository libroRepository;

    @Override
    public List<Categoria>  listarTodas() {
        List<Categoria> categorias = categoriaRepository.findAll();
        // Calcular cantidadLibros para cada categoría
        categorias.forEach(cat ->
                cat.setCantidadLibros((int) libroRepository.countByCategoria(cat))
        );
        return categorias;
    }

    @Override
    public List<Categoria> listarActivas() {
        return categoriaRepository.findByActivoTrue();
    }

    @Override
    public Categoria obtenerPorId(Long id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Categoría no encontrada"));
    }

    @Override
    public void guardar(Categoria categoria) {

        if (categoria.getId() == null) {
            //NUEVA
            categoria.setActivo(true);
        } else {
            // EDICION
            Categoria existente = obtenerPorId(categoria.getId());
            categoria.setActivo(existente.isActivo());
        }
        categoriaRepository.save(categoria);
    }

    @Override
    public void toggleEstado(Long id) {
        Categoria categoria = obtenerPorId(id);
        categoria.setActivo(!categoria.isActivo());
        categoriaRepository.save(categoria);
    }
}