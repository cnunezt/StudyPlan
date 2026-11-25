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
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import studyplan.modelo.Examen;

/** Convierte entre objetos de exámenes y el CSV local en UTF-8. */
public class ExamenArchivo {

    private static final List<String> ENCABEZADO_ANTERIOR = Arrays.asList(
            "id", "materiaId", "titulo", "fecha", "hora", "temas", "realizado");
    private static final List<String> ENCABEZADO = Arrays.asList(
            "id", "materiaId", "titulo", "fecha", "hora", "temas", "realizado", "horaFin");
    private final Path ruta;

    /** Usa {@code examenes.csv} dentro de {@link RutaDatos#directorio()}. */
    public ExamenArchivo() {
        this(RutaDatos.directorio().resolve("examenes.csv"));
    }

    /**
     * Usa un archivo CSV en una ruta explícita.
     *
     * @param ruta CSV de exámenes
     * @throws IllegalArgumentException si la ruta es {@code null}
     */
    public ExamenArchivo(Path ruta) {
        if (ruta == null) {
            throw new IllegalArgumentException("La ruta no puede ser null.");
        }
        this.ruta = ruta;
    }

    /**
     * Lee los registros en el orden del archivo.
     * Acepta el encabezado anterior sin {@code horaFin} y el actual con esa columna opcional por fila.
     * Un campo de fin vacío se interpreta como hora de finalización sin especificar.
     *
     * @return registros leídos o una lista vacía si el archivo no existe
     * @throws IOException si el archivo no se puede leer o su contenido es inválido
     */
    public List<Examen> cargar() throws IOException {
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
        List<String> encabezado = registros.get(0);
        boolean formatoAnterior = ENCABEZADO_ANTERIOR.equals(encabezado);
        if (!formatoAnterior && !ENCABEZADO.equals(encabezado)) {
            throw new IOException("Registro 1 inválido: se esperaba "
                    + String.join(",", ENCABEZADO_ANTERIOR) + " o " + String.join(",", ENCABEZADO) + ".");
        }

        List<Examen> examenes = new ArrayList<>();
        for (int indice = 1; indice < registros.size(); indice++) {
            List<String> campos = registros.get(indice);
            int registro = indice + 1;
            if (campos.size() != encabezado.size()) {
                throw new IOException("Registro " + registro + " inválido: se requieren "
                        + encabezado.size() + " campos.");
            }
            LocalDate fecha;
            try {
                fecha = LocalDate.parse(campos.get(3));
            } catch (DateTimeParseException excepcion) {
                throw new IOException("Registro " + registro + ": fecha inválida '"
                        + campos.get(3) + "'; se esperaba una fecha ISO como 2026-11-08.", excepcion);
            }
            LocalTime inicio = leerHora(campos.get(4), "hora de inicio", registro);
            String textoRealizado = campos.get(6);
            if (!"true".equals(textoRealizado) && !"false".equals(textoRealizado)) {
                throw new IOException("Registro " + registro + ": realizado inválido '"
                        + textoRealizado + "'; solo se permite true o false.");
            }
            Examen examen = new Examen(campos.get(0), campos.get(1), campos.get(2), fecha,
                    inicio, campos.get(5), Boolean.parseBoolean(textoRealizado));
            if (!formatoAnterior && !campos.get(7).isEmpty()) {
                LocalTime fin = leerHora(campos.get(7), "hora de finalización", registro);
                validarHorario(inicio, fin, registro);
                examen.setHoraFin(fin);
            }
            examenes.add(examen);
        }
        return examenes;
    }

    /**
     * Valida los datos, crea el directorio padre si hace falta y escribe el CSV completo
     * en un temporal junto al destino. Si el sistema no admite el movimiento atómico,
     * intenta un reemplazo ordinario, que puede dejar el destino en estado indefinido si falla.
     * Siempre escribe el encabezado actual y deja vacío el campo {@code horaFin} si falta.
     *
     * @param examenes registros que reemplazarán el contenido del CSV
     * @throws IOException si faltan campos obligatorios o la hora final no es posterior al inicio, o si falla la escritura o el reemplazo
     */
    public void guardar(List<Examen> examenes) throws IOException {
        if (examenes == null) {
            throw new IOException("La lista de exámenes no puede ser null.");
        }
        List<List<String>> registros = new ArrayList<>();
        registros.add(ENCABEZADO);
        // Validar y copiar antes de crear el temporal o reemplazar datos.
        for (int indice = 0; indice < examenes.size(); indice++) {
            Examen examen = examenes.get(indice);
            int registro = indice + 2;
            if (examen == null) {
                throw new IOException("Registro " + registro + " inválido: el examen es null.");
            }
            LocalTime inicio = examen.getHoraInicio();
            LocalTime fin = examen.getHoraFin();
            if (examen.getId() == null || examen.getMateriaId() == null || examen.getTitulo() == null
                    || examen.getFecha() == null || inicio == null || examen.getTemas() == null) {
                throw new IOException("Registro " + registro + " inválido: faltan campos obligatorios.");
            }
            validarHorario(inicio, fin, registro);
            registros.add(Arrays.asList(examen.getId(), examen.getMateriaId(), examen.getTitulo(),
                    examen.getFecha().toString(), inicio.toString(), examen.getTemas(),
                    Boolean.toString(examen.isRealizado()), fin == null ? "" : fin.toString()));
        }

        Path destino = ruta.toAbsolutePath();
        Files.createDirectories(destino.getParent());
        Path temporal = Files.createTempFile(destino.getParent(), "examenes-", ".tmp");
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

    private LocalTime leerHora(String valor, String campo, int registro) throws IOException {
        try {
            return LocalTime.parse(valor);
        } catch (DateTimeParseException excepcion) {
            throw new IOException("Registro " + registro + ": " + campo + " inválida '"
                    + valor + "'; se esperaba una hora como 09:30 o 09:30:45.", excepcion);
        }
    }

    private void validarHorario(LocalTime inicio, LocalTime fin, int registro) throws IOException {
        if (fin != null && !fin.isAfter(inicio)) {
            throw new IOException("Registro " + registro
                    + ": la hora de finalización debe ser posterior a la hora de inicio del mismo día.");
        }
    }
}
