package studyplan.servicio;

import java.io.IOException;
import java.util.List;
import java.util.UUID;
import studyplan.modelo.Examen;
import studyplan.modelo.Materia;
import studyplan.modelo.Tarea;
import studyplan.persistencia.ExamenArchivo;
import studyplan.persistencia.MateriaArchivo;
import studyplan.persistencia.TareaArchivo;

/** Gestiona el catálogo de materias y protege las referencias de tareas y exámenes. */
public class MateriaServicio {

    private final MateriaArchivo archivo;
    private final TareaArchivo tareaArchivo;
    private final ExamenArchivo examenArchivo;

    public MateriaServicio() {
        this(new MateriaArchivo());
    }

    public MateriaServicio(MateriaArchivo archivo) {
        this(archivo, new TareaArchivo(), new ExamenArchivo());
    }

    /**
     * @param archivo archivo de materias
     * @param tareaArchivo archivo de tareas consultado al eliminar una materia
     * @param examenArchivo archivo de exámenes consultado al eliminar una materia
     * @throws IllegalArgumentException si falta alguna dependencia
     */
    public MateriaServicio(MateriaArchivo archivo, TareaArchivo tareaArchivo, ExamenArchivo examenArchivo) {
        if (archivo == null) {
            throw new IllegalArgumentException("El archivo de materias no puede ser null.");
        }
        if (tareaArchivo == null || examenArchivo == null) {
            throw new IllegalArgumentException("Los archivos de tareas y exámenes son obligatorios.");
        }
        this.archivo = archivo;
        this.tareaArchivo = tareaArchivo;
        this.examenArchivo = examenArchivo;
    }

    /**
     * @return materias en el orden del CSV o una lista vacía si el archivo no existe
     * @throws IOException si el archivo no se puede leer o contiene datos inválidos
     */
    public List<Materia> listar() throws IOException {
        return archivo.cargar();
    }

    /**
     * @param id identificador exacto que se quiere buscar
     * @return materia cuyo ID coincide
     * @throws IllegalArgumentException si el ID está vacío o no existe
     * @throws IOException si falla la lectura del CSV
     */
    public Materia buscarPorId(String id) throws IOException {
        validarId(id);
        return buscarEnLista(archivo.cargar(), id);
    }

    /**
     * Crea y guarda una materia con un ID nuevo.
     *
     * @param nombre nombre visible, obligatorio y sin espacios exteriores al guardarse
     * @param profesor nombre del profesor, recortado o vacío si es nulo
     * @param descripcion descripción, que se guarda vacía si es nula
     * @return materia que se guardó
     * @throws IllegalArgumentException si el nombre está vacío
     * @throws IOException si falla la lectura o escritura de los CSV
     */
    public Materia agregar(String nombre, String profesor, String descripcion) throws IOException {
        String nombreLimpio = validarNombre(nombre);
        List<Materia> materias = archivo.cargar();
        Materia materia = new Materia(UUID.randomUUID().toString(), nombreLimpio,
                limpiarProfesor(profesor), descripcion == null ? "" : descripcion);
        materias.add(materia);
        archivo.guardar(materias);
        return materia;
    }

    /**
     * Edita la materia, conserva su ID y vuelve a guardar el CSV.
     *
     * @param id identificador exacto del registro
     * @param nombre nombre visible, obligatorio y sin espacios exteriores al guardarse
     * @param profesor nombre del profesor, recortado o vacío si es nulo
     * @param descripcion descripción, que se guarda vacía si es nula
     * @return materia con los cambios guardados
     * @throws IllegalArgumentException si el ID es inválido o no existe, o si el nombre está vacío
     * @throws IOException si falla la lectura o escritura de los CSV
     */
    public Materia actualizar(String id, String nombre, String profesor, String descripcion)
            throws IOException {
        validarId(id);
        String nombreLimpio = validarNombre(nombre);
        List<Materia> materias = archivo.cargar();
        Materia materia = buscarEnLista(materias, id);
        materia.setNombre(nombreLimpio);
        materia.setProfesor(limpiarProfesor(profesor));
        materia.setDescripcion(descripcion == null ? "" : descripcion);
        archivo.guardar(materias);
        return materia;
    }

    /**
     * Elimina la materia del CSV.
     * Antes revisa los ID de materia de todas las tareas y exámenes.
     *
     * @param id identificador exacto del registro
     * @throws IllegalArgumentException si el ID está vacío o no existe o está referenciado
     * @throws IOException si falla la lectura o escritura de los CSV
     */
    public void eliminar(String id) throws IOException {
        validarId(id);
        List<Materia> materias = archivo.cargar();
        Materia materia = buscarEnLista(materias, id);
        for (Tarea tarea : tareaArchivo.cargar()) {
            if (id.equals(tarea.getMateriaId())) {
                throw new IllegalArgumentException("No se puede eliminar la materia porque tiene tareas asociadas.");
            }
        }
        for (Examen examen : examenArchivo.cargar()) {
            if (id.equals(examen.getMateriaId())) {
                throw new IllegalArgumentException("No se puede eliminar la materia porque tiene exámenes asociados.");
            }
        }
        materias.remove(materia);
        archivo.guardar(materias);
    }

    private String validarNombre(String nombre) {
        if (nombre == null || nombre.trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre de la materia es obligatorio.");
        }
        return nombre.trim();
    }

    private String limpiarProfesor(String profesor) {
        return profesor == null ? "" : profesor.trim();
    }

    private void validarId(String id) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("El ID de la materia es obligatorio.");
        }
    }

    private Materia buscarEnLista(List<Materia> materias, String id) {
        for (Materia materia : materias) {
            if (id.equals(materia.getId())) {
                return materia;
            }
        }
        throw new IllegalArgumentException("No existe una materia con el ID: " + id);
    }
}
