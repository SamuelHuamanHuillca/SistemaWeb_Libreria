package libreriape.controller;

import libreriape.dto.CustomUserDetails;
import libreriape.entity.Libro;
import libreriape.service.LibroService;
import libreriape.service.MovimientoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.web.bind.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/empleado/inventario")
public class EmpleadoInventarioController {

    @Autowired
    private LibroService libroService;

    @Autowired
    private MovimientoService movimientoService;


    @GetMapping
    public String mostrarInventario(Model model,
                                    @RequestParam(required = false) String exito,
                                    @RequestParam(required = false) String errorStock) {


        model.addAttribute("listaLibros",    libroService.listarActivosConCategoriaActiva());
        model.addAttribute("mensajeExito",   exito      != null ? "Movimiento registrado correctamente." : null);
        model.addAttribute("errorStock",     errorStock != null ? errorStock : null);

        return "empleado/inventario";
    }


    @PostMapping("/entrada")
    public String registrarEntrada(@RequestParam Long libroId,
                                   @RequestParam int cantidad,
                                   @RequestParam(required = false) String observacion,
                                   @AuthenticationPrincipal CustomUserDetails user) {

        Libro libro = libroService.obtenerPorId(libroId);
        if (!libro.getProveedor().isActivo()) {
            String mensajeError = "No se puede registrar la entrada. El proveedor '" +
                    libro.getProveedor().getNombre() + "' se encuentra inactivo.";
            return "redirect:/empleado/inventario?errorStock=" +
                    java.net.URLEncoder.encode(mensajeError, java.nio.charset.StandardCharsets.UTF_8);
        }

        Long empleadoId = user.getId(); //id del usuario actual

        movimientoService.registrarMovimiento(
                libroId, "ENTRADA", cantidad, observacion, empleadoId);

        return "redirect:/empleado/inventario?exito=true";
    }


    @PostMapping("/salida")
    public String registrarSalida(@RequestParam Long libroId,
                                  @RequestParam int cantidad,
                                  @RequestParam(required = false) String observacion,
                                  @AuthenticationPrincipal CustomUserDetails user ) {

        Long empleadoId = user.getId();   //id del usuario actual

        try {
            movimientoService.registrarMovimiento(
                    libroId, "SALIDA", cantidad, observacion, empleadoId);

        } catch (RuntimeException e) {
            // Stock insuficiente → mostrar mensaje en la vista
            return "redirect:/empleado/inventario?errorStock=" +
                    java.net.URLEncoder.encode(e.getMessage(),
                            java.nio.charset.StandardCharsets.UTF_8);
        }

        return "redirect:/empleado/inventario?exito=true";
    }
}