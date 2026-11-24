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

    public List<Materia> listar() throws IOException {
        return archivo.cargar();
    }

    public Materia buscarPorId(String id) throws IOException {
        validarId(id);
        return buscarEnLista(archivo.cargar(), id);
    }

    public Materia agregar(String nombre, String profesor, String descripcion) throws IOException {
        String nombreLimpio = validarNombre(nombre);
        List<Materia> materias = archivo.cargar();
        Materia materia = new Materia(UUID.randomUUID().toString(), nombreLimpio,
                limpiarProfesor(profesor), descripcion == null ? "" : descripcion);
        materias.add(materia);
        archivo.guardar(materias);
        return materia;
    }

    public Materia actualizar(String id, String nombre, String profesor, String descripcion)
            throws IOException {
        validarId(id);
        String nombreLimpio = validarNombre(nombre);
        List<Materia> materias = archivo.cargar();
        Materia materia = buscarEnLista(materias, id);
        // Solo cambian los datos editables; el ID se conserva.
        materia.setNombre(nombreLimpio);
        materia.setProfesor(limpiarProfesor(profesor));
        materia.setDescripcion(descripcion == null ? "" : descripcion);
        archivo.guardar(materias);
        return materia;
    }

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
