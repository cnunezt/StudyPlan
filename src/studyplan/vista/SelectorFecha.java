package studyplan.vista;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Window;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

/** Muestra una fecha en un campo de solo lectura y permite elegirla desde un calendario mensual. */
public class SelectorFecha extends JPanel {

    private static final Color COLOR_FONDO = new Color(244, 247, 251);
    private static final Color COLOR_TEXTO = new Color(35, 50, 70);
    private static final Color COLOR_SELECCION = new Color(45, 85, 135);
    private static final Color COLOR_HOY = new Color(20, 108, 99);
    private static final Font FUENTE = Estilos.fuente(Font.PLAIN, 16);
    private static final Locale ESPANOL = Locale.forLanguageTag("es-MX");
    private static final DateTimeFormatter FORMATO_MES =
            DateTimeFormatter.ofPattern("MMMM 'de' uuuu", ESPANOL);
    private static final DateTimeFormatter FORMATO_DIA =
            DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'de' uuuu", ESPANOL);

    private final JTextField campo = new JTextField(10);
    private final JButton botonCalendario = new JButton("Calendario");
    private LocalDate fecha;

    /** Construye el selector sin una fecha elegida. */
    public SelectorFecha() {
        super(new BorderLayout(8, 0));
        setOpaque(false);
        campo.setEditable(false);
        campo.setFont(FUENTE);
        campo.setForeground(COLOR_TEXTO);
        campo.getAccessibleContext().setAccessibleName("Fecha seleccionada");
        add(campo, BorderLayout.CENTER);

        botonCalendario.setFont(FUENTE.deriveFont(14f));
        botonCalendario.setForeground(Color.WHITE);
        botonCalendario.setBackground(COLOR_SELECCION);
        botonCalendario.addActionListener(evento -> abrirCalendario());
        add(botonCalendario, BorderLayout.EAST);
        int anchoFecha = campo.getFontMetrics(FUENTE).stringWidth("2000-00-00");
        Insets bordeCampo = campo.getInsets();
        campo.setMinimumSize(new Dimension(anchoFecha + bordeCampo.left + bordeCampo.right + 4,
                campo.getPreferredSize().height));
    }

    /** Devuelve la fecha elegida o {@code null} si el selector está vacío. */
    public LocalDate getFecha() {
        return fecha;
    }

    /**
     * Actualiza la fecha y el texto mostrado en formato ISO.
     *
     * @param fecha fecha que se mostrará, o {@code null} para vaciar el campo
     */
    public void setFecha(LocalDate fecha) {
        this.fecha = fecha;
        campo.setText(fecha == null ? "" : fecha.toString());
        campo.setCaretPosition(0);
    }

    public void limpiar() {
        setFecha(null);
    }

    @Override
    public void setEnabled(boolean habilitado) {
        super.setEnabled(habilitado);
        campo.setEnabled(habilitado);
        botonCalendario.setEnabled(habilitado);
    }

    private void abrirCalendario() {
        Window ventana = SwingUtilities.getWindowAncestor(this);
        DialogoCalendario calendario = new DialogoCalendario(ventana);
        Pantalla.ajustarDialogo(calendario);
        calendario.setVisible(true);
    }

    /**
     * Abre el mes de la fecha seleccionada o el actual. El botón Hoy navega al mes actual.
     * La selección se confirma al pulsar un día. Cerrar o cancelar conserva la fecha anterior.
     */
    private class DialogoCalendario extends JDialog {

        private final LocalDate hoy = LocalDate.now();
        private YearMonth mes = YearMonth.from(fecha == null ? hoy : fecha);
        private final JPanel cuadricula = new JPanel(new GridLayout(7, 7, 4, 4));
        private final JLabel etiquetaMes = new JLabel("", SwingConstants.CENTER);
        private final JButton anterior = new JButton("Anterior");
        private final JButton siguiente = new JButton("Siguiente");

        DialogoCalendario(Window propietario) {
            super(propietario, "Seleccionar fecha", Dialog.ModalityType.APPLICATION_MODAL);
            setDefaultCloseOperation(DISPOSE_ON_CLOSE);

            JPanel contenido = new JPanel(new BorderLayout(0, 12));
            contenido.setBackground(Color.WHITE);
            contenido.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
            setContentPane(ContenidoDesplazable.crear(contenido, true));

            JPanel navegacion = new JPanel(new BorderLayout(8, 0));
            navegacion.setOpaque(false);
            anterior.setFont(FUENTE.deriveFont(14f));
            siguiente.setFont(FUENTE.deriveFont(14f));
            anterior.addActionListener(evento -> mostrarMes(mes.minusMonths(1)));
            siguiente.addActionListener(evento -> mostrarMes(mes.plusMonths(1)));
            etiquetaMes.setFont(FUENTE.deriveFont(Font.BOLD));
            etiquetaMes.setForeground(COLOR_TEXTO);
            etiquetaMes.setText("septiembre de 2000");
            Dimension espacioMes = etiquetaMes.getPreferredSize();
            etiquetaMes.setPreferredSize(espacioMes);
            etiquetaMes.setMinimumSize(espacioMes);
            navegacion.add(anterior, BorderLayout.WEST);
            navegacion.add(etiquetaMes, BorderLayout.CENTER);
            navegacion.add(siguiente, BorderLayout.EAST);
            contenido.add(navegacion, BorderLayout.NORTH);

            cuadricula.setOpaque(false);
            contenido.add(cuadricula, BorderLayout.CENTER);

            JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            acciones.setOpaque(false);
            JButton botonHoy = new JButton("Hoy");
            botonHoy.setFont(FUENTE.deriveFont(14f));
            botonHoy.addActionListener(evento -> mostrarMes(YearMonth.from(hoy)));
            JButton cancelar = new JButton("Cancelar");
            cancelar.setFont(FUENTE.deriveFont(14f));
            cancelar.addActionListener(evento -> dispose());
            acciones.add(botonHoy);
            acciones.add(cancelar);
            contenido.add(acciones, BorderLayout.SOUTH);

            mostrarMes(mes);
            pack();
        }

        private void mostrarMes(YearMonth nuevoMes) {
            mes = nuevoMes;
            etiquetaMes.setText(mes.format(FORMATO_MES));
            // Desactiva el salto que llevaría el calendario fuera del rango de LocalDate.
            anterior.setEnabled(!mes.equals(YearMonth.from(LocalDate.MIN)));
            siguiente.setEnabled(!mes.equals(YearMonth.from(LocalDate.MAX)));
            cuadricula.removeAll();
            for (String dia : new String[] {"Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom"}) {
                JLabel encabezado = new JLabel(dia, SwingConstants.CENTER);
                encabezado.setFont(FUENTE.deriveFont(14f));
                encabezado.setForeground(COLOR_TEXTO);
                cuadricula.add(encabezado);
            }
            int espacios = mes.atDay(1).getDayOfWeek().getValue() - 1;
            for (int celda = 0; celda < 42; celda++) {
                int dia = celda - espacios + 1;
                cuadricula.add(dia < 1 || dia > mes.lengthOfMonth()
                        ? new JLabel() : crearBotonDia(mes.atDay(dia)));
            }
            cuadricula.revalidate();
            cuadricula.repaint();
        }

        private JButton crearBotonDia(LocalDate dia) {
            boolean seleccionado = dia.equals(fecha);
            JButton boton = new JButton(Integer.toString(dia.getDayOfMonth()));
            boton.setFont(FUENTE.deriveFont(14f));
            boton.setMargin(new Insets(4, 4, 4, 4));
            boton.setOpaque(true);
            boton.setBackground(seleccionado ? COLOR_SELECCION : COLOR_FONDO);
            boton.setForeground(seleccionado ? Color.WHITE : COLOR_TEXTO);
            String descripcion = dia.format(FORMATO_DIA);
            if (dia.equals(hoy)) {
                boton.setBorder(BorderFactory.createLineBorder(COLOR_HOY, 2));
                boton.setFont(boton.getFont().deriveFont(Font.BOLD));
                descripcion += " · Hoy";
            }
            if (seleccionado) {
                descripcion += " · Fecha seleccionada";
            }
            boton.setToolTipText(descripcion);
            boton.getAccessibleContext().setAccessibleName(descripcion);
            boton.addActionListener(evento -> {
                if (SelectorFecha.this.isEnabled()) {
                    setFecha(dia);
                }
                dispose();
            });
            return boton;
        }
    }
}
