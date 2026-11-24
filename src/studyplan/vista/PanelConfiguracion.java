package studyplan.vista;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dialog;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Window;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.text.ParseException;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JFormattedTextField;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.text.DefaultFormatter;
import javax.swing.text.DefaultFormatterFactory;
import studyplan.modelo.Configuracion;
import studyplan.persistencia.ConfiguracionArchivo;
import studyplan.servicio.RespaldoServicio;
import studyplan.servicio.RespaldoServicio.RestauracionConCambiosException;

public class PanelConfiguracion extends JPanel {

    private static final Color COLOR_FONDO = new Color(244, 247, 251);
    private static final Color COLOR_TEXTO = new Color(35, 50, 70);
    private static final Color COLOR_ACENTO = new Color(45, 85, 135);
    private static final String EXITO = "Respaldo creado correctamente";

    private final RespaldoServicio respaldoServicio;
    private final ConfiguracionArchivo configuracionArchivo;
    private final JSpinner diasRecordatorios = new JSpinner(new SpinnerNumberModel(
            Configuracion.DIAS_PREDETERMINADOS, Configuracion.DIAS_MINIMOS, Configuracion.DIAS_MAXIMOS, 1));
    private final JButton botonGuardar = new JButton("Guardar configuración");
    private final JTextArea estadoConfiguracion = crearTexto("", 3, 14);
    private final JButton botonCrear = new JButton("Crear respaldo");
    private final JButton botonRestaurar = new JButton("Restaurar respaldo");
    private boolean restauracionBloqueada;

    public PanelConfiguracion() {
        this(new RespaldoServicio());
    }

    public PanelConfiguracion(RespaldoServicio respaldoServicio) {
        this(respaldoServicio, new ConfiguracionArchivo());
    }

    public PanelConfiguracion(RespaldoServicio respaldoServicio, ConfiguracionArchivo configuracionArchivo) {
        if (respaldoServicio == null) {
            throw new IllegalArgumentException("El servicio de respaldos es obligatorio.");
        }
        if (configuracionArchivo == null) {
            throw new IllegalArgumentException("El archivo de configuración es obligatorio.");
        }
        this.respaldoServicio = respaldoServicio;
        this.configuracionArchivo = configuracionArchivo;
        crearContenido();
    }

    private void crearContenido() {
        setLayout(new BorderLayout(0, 16));
        setBackground(COLOR_FONDO);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        JLabel titulo = new JLabel("Configuración y respaldos");
        titulo.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 28));
        titulo.setForeground(COLOR_TEXTO);
        add(titulo, BorderLayout.NORTH);

        JPanel tarjetas = new JPanel(new BorderLayout(0, 16));
        tarjetas.setOpaque(false);
        tarjetas.add(crearPreferencia(), BorderLayout.NORTH);
        tarjetas.add(crearRespaldos(), BorderLayout.CENTER);
        JPanel contenido = new JPanel(new BorderLayout());
        contenido.setOpaque(false);
        contenido.add(tarjetas, BorderLayout.NORTH);
        JScrollPane desplazamiento = new JScrollPane(contenido);
        desplazamiento.setBorder(BorderFactory.createEmptyBorder());
        desplazamiento.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        desplazamiento.getVerticalScrollBar().setUnitIncrement(16);
        desplazamiento.getViewport().setOpaque(false);
        desplazamiento.setOpaque(false);
        add(desplazamiento, BorderLayout.CENTER);
    }

    private JPanel crearPreferencia() {
        JSpinner.DefaultEditor editor = new JSpinner.DefaultEditor(diasRecordatorios);
        diasRecordatorios.setEditor(editor);
        JFormattedTextField campo = editor.getTextField();
        campo.setEditable(true);
        campo.setColumns(3);
        campo.setHorizontalAlignment(JFormattedTextField.RIGHT);
        campo.setFocusLostBehavior(JFormattedTextField.PERSIST);
        campo.setFormatterFactory(new DefaultFormatterFactory(new DefaultFormatter() {
            @Override
            public Object stringToValue(String texto) throws ParseException {
                try {
                    return new Configuracion(Integer.parseInt(texto.trim())).getDiasRecordatorios();
                } catch (IllegalArgumentException excepcion) {
                    throw new ParseException("Introduce un número entero entre 1 y 30.", 0);
                }
            }
        }));

        JLabel etiqueta = new JLabel("Días para mostrar próximos compromisos");
        etiqueta.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 16));
        etiqueta.setForeground(COLOR_TEXTO);
        etiqueta.setLabelFor(campo);
        JPanel entrada = new JPanel(new BorderLayout(8, 0));
        entrada.setOpaque(false);
        entrada.add(etiqueta, BorderLayout.CENTER);
        entrada.add(diasRecordatorios, BorderLayout.EAST);

        botonGuardar.addActionListener(evento -> guardarConfiguracion());
        JPanel acciones = new JPanel(new BorderLayout(0, 8));
        acciones.setOpaque(false);
        JPanel botones = new JPanel(new BorderLayout());
        botones.setOpaque(false);
        botones.add(botonGuardar, BorderLayout.WEST);
        acciones.add(botones, BorderLayout.NORTH);
        acciones.add(estadoConfiguracion, BorderLayout.CENTER);

        JPanel tarjeta = crearTarjeta();
        tarjeta.add(entrada, BorderLayout.NORTH);
        tarjeta.add(crearTexto("Incluye hoy. Por ejemplo, 7 muestra hoy y los siguientes 6 días.", 2, 16),
                BorderLayout.CENTER);
        tarjeta.add(acciones, BorderLayout.SOUTH);
        return tarjeta;
    }

    private JPanel crearRespaldos() {
        JTextArea explicacion = crearTexto("El respaldo guarda tus materias, tareas y exámenes.\n"
                + "El respaldo no incluye la preferencia de días.", 2, 16);

        botonCrear.addActionListener(evento -> solicitarCreacion());
        botonRestaurar.addActionListener(evento -> solicitarRestauracion());
        JPanel botones = new JPanel(new GridLayout(1, 2, 8, 0));
        botones.setOpaque(false);
        for (JButton boton : new JButton[] {botonCrear, botonRestaurar}) {
            boton.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
            boton.setBackground(COLOR_ACENTO);
            boton.setForeground(Color.WHITE);
            botones.add(boton);
        }

        JPanel acciones = new JPanel(new BorderLayout());
        acciones.setOpaque(false);
        acciones.add(botones, BorderLayout.WEST);

        JPanel tarjeta = crearTarjeta();
        tarjeta.add(explicacion, BorderLayout.CENTER);
        tarjeta.add(acciones, BorderLayout.SOUTH);
        return tarjeta;
    }

    private static JPanel crearTarjeta() {
        JPanel tarjeta = new JPanel(new BorderLayout(0, 12));
        tarjeta.setBackground(Color.WHITE);
        tarjeta.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        return tarjeta;
    }

    private static JTextArea crearTexto(String contenido, int filas, int tamano) {
        JTextArea texto = new JTextArea(contenido, filas, 20);
        texto.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, tamano));
        texto.setForeground(COLOR_TEXTO);
        texto.setOpaque(false);
        texto.setEditable(false);
        texto.setLineWrap(true);
        texto.setWrapStyleWord(true);
        return texto;
    }

    public void recargar() {
        JFormattedTextField campo = ((JSpinner.DefaultEditor) diasRecordatorios.getEditor()).getTextField();
        try {
            int dias = configuracionArchivo.cargar().getDiasRecordatorios();
            diasRecordatorios.setValue(dias);
            campo.setValue(dias);
            diasRecordatorios.setEnabled(true);
            botonGuardar.setEnabled(true);
            estadoConfiguracion.setText("");
        } catch (IOException excepcion) {
            campo.setText("");
            diasRecordatorios.setEnabled(false);
            botonGuardar.setEnabled(false);
            estadoConfiguracion.setText("No se pudo leer la configuración. " + excepcion.getMessage());
        }
        estadoConfiguracion.setCaretPosition(0);
    }

    private void guardarConfiguracion() {
        try {
            diasRecordatorios.commitEdit();
            int dias = (Integer) diasRecordatorios.getValue();
            configuracionArchivo.guardar(new Configuracion(dias));
            estadoConfiguracion.setText("Configuración guardada correctamente.");
        } catch (ParseException excepcion) {
            estadoConfiguracion.setText(excepcion.getMessage());
        } catch (IOException excepcion) {
            estadoConfiguracion.setText("No se pudo guardar la configuración. " + excepcion.getMessage());
        }
        estadoConfiguracion.setCaretPosition(0);
    }

    private void solicitarCreacion() {
        Path destino = elegirCarpeta("Elige la carpeta del respaldo");
        if (destino != null) {
            ejecutarRespaldo(false, () -> respaldoServicio.crearRespaldo(destino));
        }
    }

    private void solicitarRestauracion() {
        Path respaldo = elegirCarpeta("Elige el respaldo que deseas restaurar");
        if (respaldo == null) {
            return;
        }
        Path destino = elegirCarpeta("Elige dónde guardar la copia previa");
        if (destino == null) {
            return;
        }
        String explicacion = "Se reemplazarán las materias, tareas y exámenes actuales por los del respaldo. "
                + "Primero se guardará una copia de los datos actuales.";
        String rutas = "Respaldo a restaurar: " + respaldo + "\nCarpeta para la copia previa: " + destino;
        int respuesta = JOptionPane.showConfirmDialog(this, new Object[] {explicacion, textoCopiable(rutas)},
                "Confirmar restauración", JOptionPane.YES_NO_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
        if (respuesta == JOptionPane.YES_OPTION) {
            ejecutarRespaldo(true, () -> respaldoServicio.restaurarRespaldo(respaldo, destino));
        }
    }

    private Path elegirCarpeta(String titulo) {
        JFileChooser selector = new JFileChooser();
        selector.setDialogTitle(titulo);
        selector.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        selector.setAcceptAllFileFilterUsed(false);
        if (selector.showDialog(this, "Seleccionar carpeta") != JFileChooser.APPROVE_OPTION) {
            return null;
        }
        File carpeta = selector.getSelectedFile();
        if (carpeta == null || !carpeta.isDirectory()) {
            JOptionPane.showMessageDialog(this, "Selecciona una carpeta existente.", titulo,
                    JOptionPane.ERROR_MESSAGE);
            return null;
        }
        return carpeta.toPath().toAbsolutePath();
    }

    private void ejecutarRespaldo(boolean restaurar, OperacionRespaldo operacion) {
        Window ventana = SwingUtilities.getWindowAncestor(this);
        JFrame marco = ventana instanceof JFrame ? (JFrame) ventana : null;
        VentanaPrincipal principal = ventana instanceof VentanaPrincipal ? (VentanaPrincipal) ventana : null;
        int cierreAnterior = marco == null ? JFrame.DO_NOTHING_ON_CLOSE : marco.getDefaultCloseOperation();
        JDialog progreso = crearDialogoProgreso(ventana, restaurar);
        SwingWorker<Path, Void> trabajo = new SwingWorker<Path, Void>() {
            @Override
            protected Path doInBackground() throws IOException {
                return operacion.ejecutar();
            }

            @Override
            protected void done() {
                Path carpeta = null;
                Throwable error = null;
                boolean vistaActualizada = true;
                String detalleVista = null;
                try {
                    carpeta = get();
                    if (restaurar && principal != null) {
                        vistaActualizada = principal.recargarTrasRestaurar();
                        if (!vistaActualizada) {
                            bloquearEdicion(principal);
                        }
                    }
                } catch (ExecutionException excepcion) {
                    error = excepcion.getCause();
                    if (error instanceof RestauracionConCambiosException) {
                        bloquearEdicion(principal);
                    }
                } catch (InterruptedException excepcion) {
                    Thread.currentThread().interrupt();
                    error = new IOException("No se pudo obtener el resultado del respaldo.", excepcion);
                    if (restaurar) {
                        bloquearEdicion(principal);
                    }
                } catch (RuntimeException excepcion) {
                    if (carpeta == null) {
                        error = excepcion;
                    } else {
                        vistaActualizada = false;
                        detalleVista = excepcion.getMessage();
                    }
                    if (restaurar) {
                        bloquearEdicion(principal);
                    }
                } finally {
                    progreso.dispose();
                    if (marco != null) {
                        marco.setDefaultCloseOperation(cierreAnterior);
                    }
                    botonCrear.setEnabled(true);
                    botonRestaurar.setEnabled(!restauracionBloqueada);
                }
                if (error != null) {
                    mostrarError(error, restaurar);
                } else if (restaurar) {
                    mostrarResultadoRestauracion(carpeta, vistaActualizada, detalleVista);
                } else {
                    JOptionPane.showMessageDialog(PanelConfiguracion.this,
                            new Object[] {EXITO, textoCopiable(carpeta.toAbsolutePath().toString())},
                            "Respaldo", JOptionPane.INFORMATION_MESSAGE);
                }
            }
        };
        trabajo.execute();
        botonCrear.setEnabled(false);
        botonRestaurar.setEnabled(false);
        if (marco != null) {
            marco.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        }
        progreso.setVisible(true);
    }

    private JDialog crearDialogoProgreso(Window ventana, boolean restaurar) {
        String titulo = restaurar ? "Restaurando respaldo" : "Creando respaldo";
        JDialog dialogo = new JDialog(ventana, titulo, Dialog.ModalityType.DOCUMENT_MODAL);
        dialogo.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
        dialogo.setResizable(false);

        JPanel contenido = new JPanel(new BorderLayout(0, 12));
        contenido.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        JLabel mensaje = new JLabel(restaurar ? "Guardando la copia previa y restaurando los datos…"
                : "Copiando materias, tareas y exámenes…");
        JProgressBar barra = new JProgressBar();
        barra.setIndeterminate(true);
        contenido.add(mensaje, BorderLayout.NORTH);
        contenido.add(barra, BorderLayout.CENTER);
        dialogo.setContentPane(contenido);
        dialogo.pack();
        dialogo.setLocationRelativeTo(this);
        return dialogo;
    }

    private JScrollPane textoCopiable(String texto) {
        JTextArea ruta = new JTextArea(texto, 4, 48);
        ruta.setEditable(false);
        ruta.setLineWrap(true);
        ruta.setCaretPosition(0);
        return new JScrollPane(ruta);
    }

    private void mostrarResultadoRestauracion(Path copiaPrevia, boolean vistaActualizada, String detalleVista) {
        String mensaje = vistaActualizada ? "Respaldo restaurado correctamente."
                : "Los datos se restauraron, pero no se pudo actualizar la vista. Reinicia StudyPlan.";
        String detalle = "Copia previa: " + copiaPrevia.toAbsolutePath();
        if (detalleVista != null) {
            detalle += "\n" + detalleVista;
        }
        JOptionPane.showMessageDialog(this, new Object[] {mensaje, textoCopiable(detalle)}, "Restauración",
                vistaActualizada ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.WARNING_MESSAGE);
    }

    private void bloquearEdicion(VentanaPrincipal principal) {
        restauracionBloqueada = true;
        if (principal != null) {
            principal.bloquearEdicion();
        }
    }

    private void mostrarError(Throwable error, boolean restaurar) {
        String titulo = restaurar ? "Error al restaurar el respaldo" : "Error al crear el respaldo";
        String mensaje = error.getMessage();
        if (mensaje == null || mensaje.trim().isEmpty()) {
            mensaje = restaurar ? "Ocurrió un error al restaurar el respaldo." : "Ocurrió un error al crear el respaldo.";
        }
        if (error instanceof RestauracionConCambiosException) {
            mensaje += "\nLa edición y la restauración quedan bloqueadas en esta sesión.";
        }
        Object detalle = restaurar ? textoCopiable(mensaje) : mensaje;
        JOptionPane.showMessageDialog(this, detalle, titulo, JOptionPane.ERROR_MESSAGE);
    }

    @FunctionalInterface
    private interface OperacionRespaldo {
        Path ejecutar() throws IOException;
    }
}
