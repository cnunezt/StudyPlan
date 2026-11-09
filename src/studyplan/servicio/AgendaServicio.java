package studyplan.servicio;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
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

    private void validarFecha(LocalDate fecha) {
        if (fecha == null) {
            throw new IllegalArgumentException("La fecha de consulta es obligatoria.");
        }
    }
}
