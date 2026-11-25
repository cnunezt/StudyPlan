package studyplan.persistencia;

import java.nio.file.Path;

public final class RutaDatos {

    private RutaDatos() {
    }

    public static Path directorio() {
        return Path.of(System.getProperty("studyplan.datos", "datos"));
    }
}
