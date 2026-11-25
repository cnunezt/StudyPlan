package studyplan.vista;

import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.text.ParseException;
import java.time.LocalTime;
import java.util.Objects;
import javax.swing.AbstractSpinnerModel;
import javax.swing.BorderFactory;
import javax.swing.JFormattedTextField;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.event.ChangeListener;
import javax.swing.text.DefaultFormatterFactory;

public class SelectorHora extends JPanel {

    private static final Font FUENTE = new Font(Font.SANS_SERIF, Font.PLAIN, 16);
    private static final Color COLOR_TEXTO = new Color(35, 50, 70);
    private final JSpinner horas;
    private final JSpinner minutos;
    private final JLabel estado = new JLabel("Sin especificar");
    private LocalTime horaCargada;

    public SelectorHora(String nombre) {
        super(new FlowLayout(FlowLayout.LEFT, 0, 0));
        setOpaque(false);
        horas = crearSpinner(23, false, nombre + " (horas)");
        minutos = crearSpinner(59, true, nombre + " (minutos)");
        add(horas);
        JLabel separador = new JLabel(":");
        separador.setFont(FUENTE);
        add(separador);
        add(minutos);
        estado.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 0));
        estado.setForeground(COLOR_TEXTO);
        add(estado);
        ChangeListener cambio = evento -> {
            // Las horas elegidas con el selector tienen precisión de minutos.
            horaCargada = null;
            estado.setVisible(getHora() == null);
        };
        horas.addChangeListener(cambio);
        minutos.addChangeListener(cambio);
    }

    private static JSpinner crearSpinner(int maximo, boolean dosDigitos, String nombre) {
        JSpinner spinner = new JSpinner(new ModeloCircular(maximo));
        JSpinner.DefaultEditor editor = new JSpinner.DefaultEditor(spinner);
        JFormattedTextField campo = editor.getTextField();
        campo.setFormatterFactory(new DefaultFormatterFactory(new JFormattedTextField.AbstractFormatter() {
            @Override
            public Object stringToValue(String texto) throws ParseException {
                if (texto.isEmpty()) {
                    return null;
                }
                if (texto.matches("[0-9]{1,2}")) {
                    int numero = Integer.parseInt(texto);
                    if (numero <= maximo) {
                        return numero;
                    }
                }
                throw new ParseException("Escribe un número de 0 a " + maximo + ".", 0);
            }

            @Override
            public String valueToString(Object valor) {
                if (valor == null) {
                    return "";
                }
                int numero = (Integer) valor;
                return dosDigitos && numero < 10 ? "0" + numero : Integer.toString(numero);
            }
        }));
        // Confirma al salir del campo y conserva el texto si no se puede interpretar.
        campo.setFocusLostBehavior(JFormattedTextField.COMMIT);
        campo.setEditable(true);
        campo.setColumns(2);
        campo.setHorizontalAlignment(JFormattedTextField.CENTER);
        campo.setFont(FUENTE);
        campo.getAccessibleContext().setAccessibleName(nombre);
        spinner.setEditor(editor);
        return spinner;
    }

    boolean confirmarEdicion() {
        return confirmarEdicion(horas) && confirmarEdicion(minutos);
    }

    private boolean confirmarEdicion(JSpinner spinner) {
        JFormattedTextField campo = campoDe(spinner);
        String mensaje;
        try {
            spinner.commitEdit();
            if (spinner.getValue() != null) {
                campo.setValue(spinner.getValue());
                return true;
            }
            mensaje = "Este campo es obligatorio.";
        } catch (ParseException excepcion) {
            mensaje = campo.getText().trim().isEmpty()
                    ? "Este campo es obligatorio." : excepcion.getMessage();
        }
        JOptionPane.showMessageDialog(this, mensaje, campo.getAccessibleContext().getAccessibleName(),
                JOptionPane.ERROR_MESSAGE);
        campo.requestFocusInWindow();
        campo.selectAll();
        return false;
    }

    public LocalTime getHora() {
        if (horaCargada != null) {
            return horaCargada;
        }
        Integer hora = (Integer) horas.getValue();
        Integer minuto = (Integer) minutos.getValue();
        if (hora == null || minuto == null) {
            return null;
        }
        return LocalTime.of(hora, minuto);
    }

    public void setHora(LocalTime hora) {
        horas.setValue(hora == null ? null : hora.getHour());
        minutos.setValue(hora == null ? null : hora.getMinute());
        campoDe(horas).setValue(horas.getValue());
        campoDe(minutos).setValue(minutos.getValue());
        // Conservar segundos y fracciones si se guarda el examen sin cambiar este control.
        horaCargada = hora;
        estado.setVisible(hora == null);
    }

    public void limpiar() {
        setHora(null);
    }

    @Override
    public void setEnabled(boolean habilitado) {
        super.setEnabled(habilitado);
        horas.setEnabled(habilitado);
        minutos.setEnabled(habilitado);
        estado.setEnabled(habilitado);
    }

    private static JFormattedTextField campoDe(JSpinner spinner) {
        return ((JSpinner.DefaultEditor) spinner.getEditor()).getTextField();
    }

    private static final class ModeloCircular extends AbstractSpinnerModel {

        private final int maximo;
        private Integer valor;

        ModeloCircular(int maximo) {
            this.maximo = maximo;
        }

        @Override
        public Integer getValue() {
            return valor;
        }

        @Override
        public void setValue(Object nuevoValor) {
            if (nuevoValor != null
                    && (!(nuevoValor instanceof Integer) || (Integer) nuevoValor < 0 || (Integer) nuevoValor > maximo)) {
                throw new IllegalArgumentException("El valor debe estar entre 0 y " + maximo + ".");
            }
            if (!Objects.equals(valor, nuevoValor)) {
                valor = (Integer) nuevoValor;
                fireStateChanged();
            }
        }

        @Override
        public Integer getNextValue() {
            return valor == null || valor == maximo ? 0 : valor + 1;
        }

        @Override
        public Integer getPreviousValue() {
            return valor == null || valor == 0 ? maximo : valor - 1;
        }
    }
}
