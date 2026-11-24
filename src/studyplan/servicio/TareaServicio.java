package studyplan.servicio;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import studyplan.modelo.EstadoTarea;
import studyplan.modelo.Prioridad;
import studyplan.modelo.Tarea;
import studyplan.persistencia.TareaArchivo;

public class TareaServicio {

    private final TareaArchivo archivo;
    private final MateriaServicio materiaServicio;

    public TareaServicio() {
        this(new TareaArchivo(), new MateriaServicio());
    }

    public TareaServicio(TareaArchivo archivo, MateriaServicio materiaServicio) {
        if (archivo == null) {
            throw new IllegalArgumentException("El archivo de tareas no puede ser null.");
        }
        if (materiaServicio == null) {
            throw new IllegalArgumentException("El servicio de materias no puede ser null.");
        }
        this.archivo = archivo;
        this.materiaServicio = materiaServicio;
    }

    public List<Tarea> listar() throws IOException {
        return archivo.cargar();
    }

    public Tarea buscarPorId(String id) throws IOException {
        validarId(id);
        return buscarEnLista(archivo.cargar(), id);
    }

    public Tarea agregar(String materiaId, String titulo, String descripcion,
            LocalDate fechaEntrega, Prioridad prioridad) throws IOException {
        String tituloLimpio = validarTitulo(titulo);
        validarFechaYPrioridad(fechaEntrega, prioridad);
        materiaServicio.buscarPorId(materiaId);
        List<Tarea> tareas = archivo.cargar();
        Tarea tarea = new Tarea(UUID.randomUUID().toString(), materiaId, tituloLimpio,
                descripcion == null ? "" : descripcion, fechaEntrega, prioridad, EstadoTarea.PENDIENTE);
        tareas.add(tarea);
        archivo.guardar(tareas);
        return tarea;
    }

    public Tarea actualizar(String id, String materiaId, String titulo, String descripcion,
            LocalDate fechaEntrega, Prioridad prioridad, EstadoTarea estado) throws IOException {
        validarId(id);
        String tituloLimpio = validarTitulo(titulo);
        validarFechaYPrioridad(fechaEntrega, prioridad);
        if (estado == null) {
            throw new IllegalArgumentException("El estado de la tarea es obligatorio.");
        }
        List<Tarea> tareas = archivo.cargar();
        Tarea tarea = buscarEnLista(tareas, id);
        materiaServicio.buscarPorId(materiaId);
        // Solo cambian los datos editables; el ID se conserva.
        tarea.setMateriaId(materiaId);
        tarea.setTitulo(tituloLimpio);
        tarea.setDescripcion(descripcion == null ? "" : descripcion);
        tarea.setFechaEntrega(fechaEntrega);
        tarea.setPrioridad(prioridad);
        tarea.setEstado(estado);
        archivo.guardar(tareas);
        return tarea;
    }

    public void eliminar(String id) throws IOException {
        validarId(id);
        List<Tarea> tareas = archivo.cargar();
        Tarea tarea = buscarEnLista(tareas, id);
        tareas.remove(tarea);
        archivo.guardar(tareas);
    }

    private String validarTitulo(String titulo) {
        if (titulo == null || titulo.trim().isEmpty()) {
            throw new IllegalArgumentException("El título de la tarea es obligatorio.");
        }
        return titulo.trim();
    }

    private void validarFechaYPrioridad(LocalDate fechaEntrega, Prioridad prioridad) {
        if (fechaEntrega == null) {
            throw new IllegalArgumentException("La fecha de entrega es obligatoria.");
        }
        if (prioridad == null) {
            throw new IllegalArgumentException("La prioridad de la tarea es obligatoria.");
        }
    }

    private void validarId(String id) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("El ID de la tarea es obligatorio.");
        }
    }

    private Tarea buscarEnLista(List<Tarea> tareas, String id) {
        for (Tarea tarea : tareas) {
            if (id.equals(tarea.getId())) {
                return tarea;
            }
        }
        throw new IllegalArgumentException("No existe una tarea con el ID: " + id);
    }
}
