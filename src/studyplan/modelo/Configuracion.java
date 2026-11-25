package studyplan.modelo;

/** Preferencia inmutable que determina cuántos días abarca la consulta de próximos compromisos. */
public final class Configuracion {

    public static final int DIAS_MINIMOS = 1;
    public static final int DIAS_MAXIMOS = 30;
    public static final int DIAS_PREDETERMINADOS = 7;
    private final int diasRecordatorios;

    /** Crea una configuración con un periodo de siete días. */
    public Configuracion() {
        this(DIAS_PREDETERMINADOS);
    }

    /**
     * Define el periodo con el día actual incluido.
     *
     * @param diasRecordatorios número de días del periodo, de 1 a 30
     * @throws IllegalArgumentException si el valor queda fuera del intervalo
     */
    public Configuracion(int diasRecordatorios) {
        if (diasRecordatorios < DIAS_MINIMOS || diasRecordatorios > DIAS_MAXIMOS) {
            throw new IllegalArgumentException("diasRecordatorios debe estar entre 1 y 30.");
        }
        this.diasRecordatorios = diasRecordatorios;
    }

    /** Devuelve la duración del periodo. Un valor de 1 abarca solamente hoy. */
    public int getDiasRecordatorios() {
        return diasRecordatorios;
    }
}
