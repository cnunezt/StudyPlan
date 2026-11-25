package studyplan.persistencia;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import studyplan.modelo.Materia;

/** Convierte entre objetos de materias y el CSV local en UTF-8. */
public class MateriaArchivo {

    private static final List<String> ENCABEZADO =
            Arrays.asList("id", "nombre", "profesor", "descripcion");
    private final Path ruta;

    /** Usa {@code materias.csv} dentro de {@link RutaDatos#directorio()}. */
    public MateriaArchivo() {
        this(RutaDatos.directorio().resolve("materias.csv"));
    }

    /**
     * Usa un archivo CSV en una ruta explícita.
     *
     * @param ruta CSV de materias
     * @throws IllegalArgumentException si la ruta es {@code null}
     */
    public MateriaArchivo(Path ruta) {
        if (ruta == null) {
            throw new IllegalArgumentException("La ruta no puede ser null.");
        }
        this.ruta = ruta;
    }

    /**
     * Lee los registros en el orden del archivo.
     * Valida el encabezado y la cantidad de campos por registro.
     *
     * @return registros leídos o una lista vacía si el archivo no existe
     * @throws IOException si el archivo no se puede leer o su contenido es inválido
     */
    public List<Materia> cargar() throws IOException {
        BufferedReader lector;
        try {
            lector = Files.newBufferedReader(ruta, StandardCharsets.UTF_8);
        } catch (NoSuchFileException excepcion) {
            return new ArrayList<>();
        }

        List<List<String>> registros;
        try (BufferedReader entrada = lector) {
            registros = CsvUtil.leer(entrada);
        }
        if (registros.isEmpty()) {
            throw new IOException("Registro 1 inválido: el archivo está vacío; falta el encabezado.");
        }
        if (!ENCABEZADO.equals(registros.get(0))) {
            throw new IOException("Registro 1 inválido: se esperaba id,nombre,profesor,descripcion.");
        }

        List<Materia> materias = new ArrayList<>();
        for (int indice = 1; indice < registros.size(); indice++) {
            List<String> campos = registros.get(indice);
            if (campos.size() != 4) {
                throw new IOException("Registro " + (indice + 1) + " inválido: se requieren cuatro campos.");
            }
            materias.add(new Materia(campos.get(0), campos.get(1), campos.get(2), campos.get(3)));
        }
        return materias;
    }

    /**
     * Valida los datos, crea el directorio padre si hace falta y escribe el CSV completo
     * en un temporal junto al destino. Si el sistema no admite el movimiento atómico,
     * intenta un reemplazo ordinario, que puede dejar el destino en estado indefinido si falla.
     *
     * @param materias registros que reemplazarán el contenido del CSV
     * @throws IOException si hay valores nulos, o si falla la escritura o el reemplazo
     */
    public void guardar(List<Materia> materias) throws IOException {
        if (materias == null) {
            throw new IOException("La lista de materias no puede ser null.");
        }
        List<List<String>> registros = new ArrayList<>();
        registros.add(ENCABEZADO);
        // Validar y copiar antes de crear el temporal o reemplazar datos.
        for (int indice = 0; indice < materias.size(); indice++) {
            Materia materia = materias.get(indice);
            if (materia == null) {
                throw new IOException("Registro " + (indice + 2) + " inválido: la materia es null.");
            }
            List<String> campos = Arrays.asList(materia.getId(), materia.getNombre(),
                    materia.getProfesor(), materia.getDescripcion());
            if (campos.contains(null)) {
                throw new IOException("Registro " + (indice + 2) + " inválido: hay atributos null.");
            }
            registros.add(campos);
        }

        Path destino = ruta.toAbsolutePath();
        Files.createDirectories(destino.getParent());
        Path temporal = Files.createTempFile(destino.getParent(), "materias-", ".tmp");
        try {
            try (BufferedWriter escritor = Files.newBufferedWriter(temporal, StandardCharsets.UTF_8)) {
                CsvUtil.escribir(escritor, registros);
            }
            // El archivo completo se cierra antes de intentar el reemplazo.
            try {
                Files.move(temporal, destino, StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException excepcion) {
                Files.move(temporal, destino, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException | RuntimeException excepcion) {
            try {
                Files.deleteIfExists(temporal);
            } catch (IOException errorLimpieza) {
                excepcion.addSuppressed(errorLimpieza);
            }
            throw excepcion;
        }
    }
}
