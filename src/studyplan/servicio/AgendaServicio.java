package studyplan.servicio;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import studyplan.modelo.EstadoTarea;
import studyplan.modelo.Examen;
import studyplan.modelo.Tarea;

public class AgendaServicio {

    private final TareaServicio tareaServicio;
    private final ExamenServicio examenServicio;

    public AgendaServicio() {
        this(new TareaServicio(), new ExamenServicio());
    }

    public AgendaServicio(TareaServicio tareaServicio, ExamenServicio examenServicio) {
        if (tareaServicio == null) {
            throw new IllegalArgumentException("El servicio de tareas no puede ser null.");
        }
        if (examenServicio == null) {
            throw new IllegalArgumentException("El servicio de exámenes no puede ser null.");
        }
        this.tareaServicio = tareaServicio;
        this.examenServicio = examenServicio;
    }

    public List<Tarea> tareasDelDia(LocalDate fecha) throws IOException {
        validarFecha(fecha);
        List<Tarea> tareas = new ArrayList<>();
        for (Tarea tarea : tareaServicio.listar()) {
            if (fecha.equals(tarea.getFechaEntrega())) {
                tareas.add(tarea);
            }
        }
        return tareas;
    }

    public List<Examen> examenesDelDia(LocalDate fecha) throws IOException {
        validarFecha(fecha);
        List<Examen> examenes = new ArrayList<>();
        for (Examen examen : examenServicio.listar()) {
            if (fecha.equals(examen.getFecha())) {
                examenes.add(examen);
            }
        }
        examenes.sort(Comparator.comparing(Examen::getHora));
        return examenes;
    }

    public List<Tarea> tareasVencidas(LocalDate hoy) throws IOException {
        validarFecha(hoy);
        List<Tarea> tareas = new ArrayList<>();
        for (Tarea tarea : tareaServicio.listar()) {
            if (estaActiva(tarea) && tarea.getFechaEntrega().isBefore(hoy)) {
                tareas.add(tarea);
            }
        }
        tareas.sort(Comparator.comparing(Tarea::getFechaEntrega));
        return tareas;
    }

    public List<Tarea> tareasProximas(LocalDate hoy) throws IOException {
        validarFecha(hoy);
        LocalDate hasta = hoy.plusDays(6);
        List<Tarea> tareas = new ArrayList<>();
        for (Tarea tarea : tareaServicio.listar()) {
            LocalDate entrega = tarea.getFechaEntrega();
            if (estaActiva(tarea) && !entrega.isBefore(hoy) && !entrega.isAfter(hasta)) {
                tareas.add(tarea);
            }
        }
        tareas.sort(Comparator.comparing(Tarea::getFechaEntrega));
        return tareas;
    }

    public List<Examen> examenesProximos(LocalDateTime ahora) throws IOException {
        if (ahora == null) {
            throw new IllegalArgumentException("La fecha y hora de consulta son obligatorias.");
        }
        LocalDateTime hasta = ahora.toLocalDate().plusDays(6).atTime(LocalTime.MAX);
        List<Examen> examenes = new ArrayList<>();
        for (Examen examen : examenServicio.listar()) {
            LocalDateTime inicio = examen.getFecha().atTime(examen.getHora());
            if (!examen.isRealizado() && !inicio.isBefore(ahora) && !inicio.isAfter(hasta)) {
                examenes.add(examen);
            }
        }
        examenes.sort(Comparator.comparing(Examen::getFecha).thenComparing(Examen::getHora));
        return examenes;
    }

    private boolean estaActiva(Tarea tarea) {
        return tarea.getEstado() == EstadoTarea.PENDIENTE
                || tarea.getEstado() == EstadoTarea.EN_PROCESO;
    }

    private void validarFecha(LocalDate fecha) {
        if (fecha == null) {
            throw new IllegalArgumentException("La fecha de consulta es obligatoria.");
        }
    }
}
