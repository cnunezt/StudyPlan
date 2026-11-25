package studyplan.servicio;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;
import studyplan.modelo.Examen;
import studyplan.persistencia.ExamenArchivo;

/** Gestiona exámenes en su CSV y comprueba que cada alta o actualización apunte a una materia existente. */
public class ExamenServicio {

    private final ExamenArchivo archivo;
    private final MateriaServicio materiaServicio;

    public ExamenServicio() {
        this(new ExamenArchivo(), new MateriaServicio());
    }

    /**
     * @param archivo archivo de exámenes
     * @param materiaServicio servicio que comprueba el ID de la materia
     * @throws IllegalArgumentException si falta alguna dependencia
     */
    public ExamenServicio(ExamenArchivo archivo, MateriaServicio materiaServicio) {
        if (archivo == null) {
            throw new IllegalArgumentException("El archivo de exámenes no puede ser null.");
        }
        if (materiaServicio == null) {
            throw new IllegalArgumentException("El servicio de materias no puede ser null.");
        }
        this.archivo = archivo;
        this.materiaServicio = materiaServicio;
    }

    /**
     * @return exámenes en el orden del CSV o una lista vacía si el archivo no existe
     * @throws IOException si el archivo no se puede leer o contiene datos inválidos
     */
    public List<Examen> listar() throws IOException {
        return archivo.cargar();
    }

    /**
     * @param id identificador exacto que se quiere buscar
     * @return examen cuyo ID coincide
     * @throws IllegalArgumentException si el ID está vacío o no existe
     * @throws IOException si falla la lectura del CSV
     */
    public Examen buscarPorId(String id) throws IOException {
        validarId(id);
        return buscarEnLista(archivo.cargar(), id);
    }

    /**
     * Crea y guarda un examen con un ID nuevo y marcado como no realizado.
     *
     * @param materiaId ID de una materia existente
     * @param titulo título obligatorio, que se guarda sin espacios exteriores
     * @param fecha día del examen, obligatorio
     * @param horaInicio hora de inicio obligatoria
     * @param horaFin hora obligatoria, posterior al inicio y del mismo día
     * @param temas contenido, que se guarda vacío si es nulo
     * @return examen que se guardó
     * @throws IllegalArgumentException si falta un dato obligatorio, el horario es inválido o la materia no existe
     * @throws IOException si falla la lectura o escritura de los CSV
     */
    public Examen agregar(String materiaId, String titulo, LocalDate fecha,
            LocalTime horaInicio, LocalTime horaFin, String temas) throws IOException {
        String tituloLimpio = validarTitulo(titulo);
        validarFechaYHoras(fecha, horaInicio, horaFin);
        materiaServicio.buscarPorId(materiaId);
        List<Examen> examenes = archivo.cargar();
        Examen examen = new Examen(UUID.randomUUID().toString(), materiaId, tituloLimpio,
                fecha, horaInicio, horaFin, temas == null ? "" : temas, false);
        examenes.add(examen);
        archivo.guardar(examenes);
        return examen;
    }

    /**
     * Edita el examen, conserva su ID y vuelve a guardar el CSV.
     *
     * @param id identificador exacto del registro
     * @param materiaId ID de una materia existente
     * @param titulo título obligatorio, que se guarda sin espacios exteriores
     * @param fecha día del examen, obligatorio
     * @param horaInicio hora de inicio obligatoria
     * @param horaFin hora obligatoria, posterior al inicio y del mismo día
     * @param temas contenido, que se guarda vacío si es nulo
     * @param realizado indica si ya se realizó el examen
     * @return examen con los cambios guardados
     * @throws IllegalArgumentException si el ID es inválido o no existe, o si falta un dato obligatorio, el horario es inválido o la materia no existe
     * @throws IOException si falla la lectura o escritura de los CSV
     */
    public Examen actualizar(String id, String materiaId, String titulo, LocalDate fecha,
            LocalTime horaInicio, LocalTime horaFin, String temas, boolean realizado) throws IOException {
        validarId(id);
        String tituloLimpio = validarTitulo(titulo);
        validarFechaYHoras(fecha, horaInicio, horaFin);
        List<Examen> examenes = archivo.cargar();
        Examen examen = buscarEnLista(examenes, id);
        materiaServicio.buscarPorId(materiaId);
        examen.setMateriaId(materiaId);
        examen.setTitulo(tituloLimpio);
        examen.setFecha(fecha);
        examen.setHoraInicio(horaInicio);
        examen.setHoraFin(horaFin);
        examen.setTemas(temas == null ? "" : temas);
        examen.setRealizado(realizado);
        archivo.guardar(examenes);
        return examen;
    }

    /**
     * Elimina el examen del CSV.
     *
     * @param id identificador exacto del registro
     * @throws IllegalArgumentException si el ID está vacío o no existe
     * @throws IOException si falla la lectura o escritura de los CSV
     */
    public void eliminar(String id) throws IOException {
        validarId(id);
        List<Examen> examenes = archivo.cargar();
        Examen examen = buscarEnLista(examenes, id);
        examenes.remove(examen);
        archivo.guardar(examenes);
    }

    private String validarTitulo(String titulo) {
        if (titulo == null || titulo.trim().isEmpty()) {
            throw new IllegalArgumentException("El título del examen es obligatorio.");
        }
        return titulo.trim();
    }

    private void validarFechaYHoras(LocalDate fecha, LocalTime horaInicio, LocalTime horaFin) {
        if (fecha == null) {
            throw new IllegalArgumentException("La fecha del examen es obligatoria.");
        }
        if (horaInicio == null || horaFin == null) {
            throw new IllegalArgumentException("Selecciona la hora de inicio y la hora de finalización.");
        }
        if (!horaFin.isAfter(horaInicio)) {
            throw new IllegalArgumentException(
                    "La hora de finalización debe ser posterior a la hora de inicio del mismo día.");
        }
    }

    private void validarId(String id) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("El ID del examen es obligatorio.");
        }
    }

    private Examen buscarEnLista(List<Examen> examenes, String id) {
        for (Examen examen : examenes) {
            if (id.equals(examen.getId())) {
                return examen;
            }
        }
        throw new IllegalArgumentException("No existe un examen con el ID: " + id);
    }
}
