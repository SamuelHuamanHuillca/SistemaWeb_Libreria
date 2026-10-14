package libreriape.controller;

import libreriape.entity.Movimiento;
import libreriape.service.EmpleadoService;
import libreriape.service.MovimientoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Controller
@RequestMapping("/admin/movimientos")

public class AdminMovimientoController {

    @Autowired
    private MovimientoService movimientoService;

    @Autowired
    private EmpleadoService empleadoService;


    @GetMapping
    public String mostrarMovimientos(Model model,
                                     @RequestParam(required = false) String tipo,
                                     @RequestParam(required = false) Long usuarioId,
                                     @RequestParam(required = false) String fechaDesde,
                                     @RequestParam(required = false) String fechaHasta) {

        List<Movimiento> lista = movimientoService. filtrar(
                tipo, usuarioId, fechaDesde, fechaHasta);

        int totalEntradas = (int) lista.stream()
                .filter(m -> "ENTRADA".equals(m.getTipo()))
                .count();
        int totalSalidas = (int) lista.stream()
                .filter(m -> "SALIDA".equals(m.getTipo()))
                .count();


        model.addAttribute("listaMovimientos", lista);
        //Para el select de empleado que deseo filtrar
        model.addAttribute("listaEmpleados",   empleadoService.listarTodos());
        model.addAttribute("totalMovimientos", lista.size());
        model.addAttribute("totalEntradas",    totalEntradas);
        model.addAttribute("totalSalidas",     totalSalidas);

        return "admin/movimientos";
    }
}