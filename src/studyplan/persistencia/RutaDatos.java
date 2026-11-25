package studyplan.persistencia;

import java.nio.file.Path;

/** Centraliza la ruta de los CSV, la configuración y los datos que usa el servicio de respaldos. */
public final class RutaDatos {

    private RutaDatos() {
    }

    /**
     * Consulta la propiedad {@code studyplan.datos}. Si falta, usa {@code datos} relativo al
     * directorio de trabajo. Al ejecutar desde la raíz del proyecto, queda en el repositorio.
     * El lanzador del JAR cambia primero a su propia carpeta. El ejecutable de Windows recibe
     * la ruta junto al ejecutable mediante {@code $BINDIR}.
     *
     * @return ruta indicada por la propiedad o ruta relativa predeterminada
     * @throws java.nio.file.InvalidPathException si la ruta indicada no es válida
     */
    public static Path directorio() {
        return Path.of(System.getProperty("studyplan.datos", "datos"));
    }
}
