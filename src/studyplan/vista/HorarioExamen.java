package studyplan.vista;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import studyplan.modelo.Examen;

final class HorarioExamen {

    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("H:mm", Locale.ROOT);

    private HorarioExamen() {
    }

    static String formatear(LocalTime hora) {
        return hora.format(FORMATO_HORA);
    }

    static String formatear(Examen examen) {
        String inicio = formatear(examen.getHoraInicio());
        return examen.getHoraFin() == null ? inicio : inicio + " – " + formatear(examen.getHoraFin());
    }
}
