package libreriape.service.impl;

import libreriape.entity.Libro;
import libreriape.entity.Categoria;
import libreriape.entity.Proveedor;
import libreriape.repository.LibroRepository;
import libreriape.repository.CategoriaRepository;
import libreriape.repository.ProveedorRepository;
import libreriape.service.LibroService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;

@Service
public class LibroServiceImpl implements LibroService {


    private static final String RUTA_IMAGENES = "src/main/resources/static/Img/";

    @Autowired
    private LibroRepository libroRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private ProveedorRepository proveedorRepository;

    @Override
    public List<Libro> listarTodos() {
        return libroRepository.findAll();
    }

    @Override
    public List<Libro> listarActivosConCategoriaActiva() {
        return libroRepository.findByActivoTrueAndCategoriaActivoTrue();
    }

    @Override
    public Libro obtenerPorId(Long id) {
        return libroRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Libro no encontrado"));
    }

    @Override
    public void guardar(Libro libro, MultipartFile archivoImagen) {

        boolean esNuevo = (libro.getId() == null);

        if (libro.getCategoria() != null && libro.getCategoria().getId() != null) {
            Categoria cat = categoriaRepository.findById(libro.getCategoria().getId())
                    .orElseThrow(() -> new RuntimeException("Categoría no encontrada"));
            libro.setCategoria(cat);
        }

        if (libro.getProveedor() != null && libro.getProveedor().getId() != null) {
            Proveedor prov = proveedorRepository.findById(libro.getProveedor().getId())
                    .orElseThrow(() -> new RuntimeException("Proveedor no encontrado"));
            libro.setProveedor(prov);
        }

        if (esNuevo) {

            libro.setActivo(true);
            libro.setStock(0);

        } else {


            Libro existente = obtenerPorId(libro.getId());
            libro.setActivo(existente.isActivo());
            libro.setStock(existente.getStock());
            // Si no sube imagen nueva, conservar la anterior
            if (archivoImagen == null || archivoImagen.isEmpty()) {

                libro.setImagen(existente.getImagen());
            }
        }

        // ──Si subiste una imagen nueva  ───


        if (archivoImagen != null && !archivoImagen.isEmpty()) {
            try {

                Path dirPath = Paths.get(RUTA_IMAGENES);

                // Crea carpeta  si no existe
                if (!Files.exists(dirPath)) {
                    Files.createDirectories(dirPath);
                }

                String extension  = obtenerExtension(archivoImagen.getOriginalFilename());

                //id random pa imagen
                String nombreArchivo = UUID.randomUUID().toString() + extension;

                // Efectuamos que la ruta (dirPath) sea unica gracias a UUID
                Path rutaArchivo = dirPath.resolve(nombreArchivo);

                //guarda la imagen en disco
                Files.write(rutaArchivo, archivoImagen.getBytes());

                libro.setImagen(nombreArchivo);

            } catch (IOException e) {

                throw new RuntimeException("Error al guardar la imagen: " + e.getMessage());
            }
        }

        libroRepository.save(libro);
    }

    @Override
    public void toggleEstado(Long id) {
        Libro libro = obtenerPorId(id);
        libro.setActivo(!libro.isActivo());
        libroRepository.save(libro);
    }


    private String obtenerExtension(String nombreArchivo) {
        if (nombreArchivo != null && nombreArchivo.contains(".")) {
            return nombreArchivo.substring(nombreArchivo.lastIndexOf("."));
        }
        return ".jpg";
    }
}