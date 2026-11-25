package studyplan.servicio;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import studyplan.modelo.EstadoTarea;
import studyplan.modelo.Prioridad;
import studyplan.modelo.Tarea;
import studyplan.persistencia.TareaArchivo;

/** Gestiona tareas en su CSV y comprueba que cada alta o actualización apunte a una materia existente. */
public class TareaServicio {

    private final TareaArchivo archivo;
    private final MateriaServicio materiaServicio;

    public TareaServicio() {
        this(new TareaArchivo(), new MateriaServicio());
    }

    /**
     * @param archivo archivo de tareas
     * @param materiaServicio servicio que comprueba el ID de la materia
     * @throws IllegalArgumentException si falta alguna dependencia
     */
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

    /**
     * @return tareas en el orden del CSV o una lista vacía si el archivo no existe
     * @throws IOException si el archivo no se puede leer o contiene datos inválidos
     */
    public List<Tarea> listar() throws IOException {
        return archivo.cargar();
    }

    /**
     * @param id identificador exacto que se quiere buscar
     * @return tarea cuyo ID coincide
     * @throws IllegalArgumentException si el ID está vacío o no existe
     * @throws IOException si falla la lectura del CSV
     */
    public Tarea buscarPorId(String id) throws IOException {
        validarId(id);
        return buscarEnLista(archivo.cargar(), id);
    }

    /**
     * Crea y guarda una tarea con un ID nuevo y estado pendiente.
     *
     * @param materiaId ID de una materia existente
     * @param titulo título obligatorio, que se guarda sin espacios exteriores
     * @param descripcion detalle, que se guarda vacío si es nulo
     * @param fechaEntrega fecha de entrega obligatoria
     * @param prioridad nivel de prioridad obligatorio
     * @return tarea que se guardó
     * @throws IllegalArgumentException si falta un dato obligatorio o la materia no existe
     * @throws IOException si falla la lectura o escritura de los CSV
     */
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

    /**
     * Edita la tarea, conserva su ID y vuelve a guardar el CSV.
     *
     * @param id identificador exacto del registro
     * @param materiaId ID de una materia existente
     * @param titulo título obligatorio, que se guarda sin espacios exteriores
     * @param descripcion detalle, que se guarda vacío si es nulo
     * @param fechaEntrega fecha de entrega obligatoria
     * @param prioridad nivel de prioridad obligatorio
     * @param estado estado de avance obligatorio
     * @return tarea con los cambios guardados
     * @throws IllegalArgumentException si el ID es inválido o no existe, o si falta un dato obligatorio o la materia no existe
     * @throws IOException si falla la lectura o escritura de los CSV
     */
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
        tarea.setMateriaId(materiaId);
        tarea.setTitulo(tituloLimpio);
        tarea.setDescripcion(descripcion == null ? "" : descripcion);
        tarea.setFechaEntrega(fechaEntrega);
        tarea.setPrioridad(prioridad);
        tarea.setEstado(estado);
        archivo.guardar(tareas);
        return tarea;
    }

    /**
     * Elimina la tarea del CSV.
     *
     * @param id identificador exacto del registro
     * @throws IllegalArgumentException si el ID está vacío o no existe
     * @throws IOException si falla la lectura o escritura de los CSV
     */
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
