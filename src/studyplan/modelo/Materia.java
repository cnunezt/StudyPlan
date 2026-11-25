package studyplan.modelo;

/** Materia identificada por un ID estable que tareas y exámenes usan como referencia. */
public class Materia {

    private final String id;
    private String nombre;
    private String profesor;
    private String descripcion;

    /**
     * Crea la materia con los valores recibidos. El servicio valida los datos al registrarla.
     *
     * @param id identificador que se conserva aunque cambie el nombre
     * @param nombre nombre visible de la materia
     * @param profesor nombre del profesor
     * @param descripcion descripción de la materia
     */
    public Materia(String id, String nombre, String profesor, String descripcion) {
        this.id = id;
        this.nombre = nombre;
        this.profesor = profesor;
        this.descripcion = descripcion;
    }

    public String getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getProfesor() {
        return profesor;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public void setProfesor(String profesor) {
        this.profesor = profesor;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }
}
