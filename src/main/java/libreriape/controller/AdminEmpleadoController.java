package libreriape.controller;


import libreriape.entity.Empleado;
import libreriape.entity.HorarioUnDIa;
import libreriape.service.EmpleadoService;
import libreriape.service.HorarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

@Controller
public class AdminEmpleadoController {

    @Autowired
    private EmpleadoService empleadoService;

    @Autowired
    private HorarioService horarioService;


    @GetMapping("/admin/empleados")
    public String mostrarEmpleados( Model model,
                                   @RequestParam(required = false) String exito) {

        List<Empleado> todos = empleadoService.listarTodos();
        List<HorarioUnDIa> horarioUnDIas = horarioService.listarTodos();

        // Obten IDs de empleados que ya tienen al menos un horario
        Set<Long> conHorario = horarioUnDIas.stream()
                .map(h -> h.getEmpleado().getId())
                .collect(java.util.stream.Collectors.toSet());

        model.addAttribute("listaEmpleados", empleadoService.listarTodos());
        model.addAttribute("listaHorarios",  horarioService.listarTodos());

        model.addAttribute("empleadosSinHorario",

                todos.stream()

                //filtrame todos los empleados activos que no tenga id de horarios vinculados
                .filter(e -> e.isActivo() && !conHorario.contains(e.getId()))
                .collect(java.util.stream.Collectors.toList()));

        model.addAttribute("empleado",       new Empleado());
        model.addAttribute("horario",        new HorarioUnDIa());
        model.addAttribute("mensajeExito",   exito != null ? "Operación realizada correctamente." : null);

        return "admin/empleados";
    }


    @PostMapping("/admin/empleados/guardar")
    public String guardarEmpleado(@ModelAttribute Empleado empleado) {
        empleadoService.guardar(empleado);
        return "redirect:/admin/empleados?exito=true";
    }

    @GetMapping("/admin/empleados/estado/{id}")
    public String toggleEstado(@PathVariable Long id) {
        empleadoService.toggleEstado(id);
        return "redirect:/admin/empleados";
    }



    // ─── POST /admin/horarios/guardar ──────────────────────────────
    @PostMapping("/admin/horarioUnDIas/guardar")
    public String guardarHorarioMultiple(

            @RequestParam("empleado.id") Long empleadoId,


            @RequestParam(required = false) String lunes,
            @RequestParam(required = false) String martes,
            @RequestParam(required = false) String miercoles,
            @RequestParam(required = false) String jueves,
            @RequestParam(required = false) String viernes,
            @RequestParam(required = false) String sabado

    ) {

        Empleado empleado = empleadoService.obtenerPorId(empleadoId);

        // Eliminar horarios asignados a ese empleado.
        horarioService.eliminarPorEmpleado(empleado);

        //"Los String Ejemplo "Lunes" son fijos , el que sigue contiene turnos  mañama/tarde/noche con)"
        guardarDia(empleado, "LUNES", lunes);
        guardarDia(empleado, "MARTES", martes);
        guardarDia(empleado, "MIERCOLES", miercoles);
        guardarDia(empleado, "JUEVES", jueves);
        guardarDia(empleado, "VIERNES", viernes);
        guardarDia(empleado, "SABADO", sabado);

        return "redirect:/admin/empleados";
    }


    // metodo para guardar los horarios/turno  de cada dia
    private void guardarDia(Empleado empleado, String dia, String turno) {

        // El select de turno tiene algo ? xq quiza dejaron los turnos del dia  sin asignar y x ello el if evitar guardar datos vacios..
        if (turno != null && !turno.isBlank()) {

            HorarioUnDIa horarioUnDIa = new HorarioUnDIa();

            horarioUnDIa.setEmpleado(empleado);
            horarioUnDIa.setDiaSemana(dia);
            horarioUnDIa.setTurno(turno);

            horarioService.guardar(horarioUnDIa);
        }
    }


    @GetMapping("/admin/horarioUnDIas/eliminar/{id}")
    //  Elimina  horarios asignados  a ese empleado .
    public String eliminarHorario(@PathVariable Long id) {

        Empleado empleado = empleadoService.obtenerPorId(id);

        horarioService.eliminarPorEmpleado(empleado);

        return "redirect:/admin/empleados";
    }
}