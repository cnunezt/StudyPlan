package studyplan.vista;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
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

/** Edita la preferencia de recordatorios y coordina la creación y restauración de respaldos. */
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

    /**
     * Construye el panel con sus dependencias de datos.
     *
     * @param respaldoServicio servicio que copia y restaura los CSV
     * @param configuracionArchivo archivo de preferencias que se lee y se guarda
     * @throws IllegalArgumentException si falta alguna dependencia
     */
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
        titulo.setFont(Estilos.fuente(Font.BOLD, 28));
        titulo.setForeground(COLOR_TEXTO);
        add(titulo, BorderLayout.NORTH);

        JPanel tarjetas = new JPanel(new BorderLayout(0, 16));
        tarjetas.setOpaque(false);
        tarjetas.add(crearPreferencia(), BorderLayout.NORTH);
        tarjetas.add(crearRespaldos(), BorderLayout.CENTER);
        add(ContenidoDesplazable.crear(tarjetas, false), BorderLayout.CENTER);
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
        etiqueta.setFont(Estilos.fuente(Font.PLAIN, 16));
        etiqueta.setForeground(COLOR_TEXTO);
        etiqueta.setLabelFor(campo);
        JPanel entrada = new JPanel(new BorderLayout(0, 4));
        entrada.setOpaque(false);
        entrada.add(etiqueta, BorderLayout.NORTH);
        entrada.add(diasRecordatorios, BorderLayout.WEST);

        botonGuardar.addActionListener(evento -> guardarConfiguracion());
        JPanel acciones = new JPanel(new BorderLayout(0, 8));
        acciones.setOpaque(false);
        JPanel botones = new JPanel(new BorderLayout());
        botones.setOpaque(false);
        botones.add(botonGuardar, BorderLayout.WEST);
        acciones.add(botones, BorderLayout.NORTH);
        acciones.add(Estilos.desplazarTexto(estadoConfiguracion), BorderLayout.CENTER);

        JPanel tarjeta = crearTarjeta();
        tarjeta.add(entrada, BorderLayout.NORTH);
        JTextArea ayuda = crearTexto("Incluye hoy. Por ejemplo, 7 muestra hoy y los siguientes 6 días.", 2, 16);
        tarjeta.add(Estilos.desplazarTexto(ayuda), BorderLayout.CENTER);
        tarjeta.add(acciones, BorderLayout.SOUTH);
        return tarjeta;
    }

    private JPanel crearRespaldos() {
        JTextArea explicacion = crearTexto("El respaldo guarda tus materias, tareas y exámenes.\n"
                + "El respaldo no incluye la preferencia de días.", 3, 16);

        botonCrear.addActionListener(evento -> solicitarCreacion());
        botonRestaurar.addActionListener(evento -> solicitarRestauracion());
        JPanel botones = new JPanel(new GridLayout(1, 2, 8, 0));
        botones.setOpaque(false);
        for (JButton boton : new JButton[] {botonCrear, botonRestaurar}) {
            boton.setFont(Estilos.fuente(Font.PLAIN, 14));
            boton.setBackground(COLOR_ACENTO);
            boton.setForeground(Color.WHITE);
            botones.add(boton);
        }

        JPanel acciones = new JPanel(new BorderLayout());
        acciones.setOpaque(false);
        acciones.add(botones, BorderLayout.WEST);

        JPanel tarjeta = crearTarjeta();
        tarjeta.add(Estilos.desplazarTexto(explicacion), BorderLayout.CENTER);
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
        texto.setFont(Estilos.fuente(Font.PLAIN, tamano));
        texto.setForeground(COLOR_TEXTO);
        texto.setOpaque(false);
        texto.setEditable(false);
        texto.setLineWrap(true);
        texto.setWrapStyleWord(true);
        return texto;
    }

    /** Lee la preferencia guardada y deshabilita su edición si falla la lectura. Se llama desde el hilo de eventos. */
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
        JOptionPane confirmacion = new JOptionPane(textoCopiable(explicacion + "\n\n" + rutas),
                JOptionPane.WARNING_MESSAGE, JOptionPane.YES_NO_CANCEL_OPTION);
        mostrarDialogo(confirmacion, "Confirmar restauración");
        if (Integer.valueOf(JOptionPane.YES_OPTION).equals(confirmacion.getValue())) {
            ejecutarRespaldo(true, () -> respaldoServicio.restaurarRespaldo(respaldo, destino));
        }
    }

    private Path elegirCarpeta(String titulo) {
        JFileChooser selector = new JFileChooser() {
            @Override
            protected JDialog createDialog(Component padre) {
                JDialog dialogo = super.createDialog(padre);
                Pantalla.ajustarDialogo(dialogo);
                return dialogo;
            }
        };
        selector.setDialogTitle(titulo);
        selector.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        selector.setAcceptAllFileFilterUsed(false);
        if (selector.showDialog(this, "Seleccionar carpeta") != JFileChooser.APPROVE_OPTION) {
            return null;
        }
        File carpeta = selector.getSelectedFile();
        if (carpeta == null || !carpeta.isDirectory()) {
            mostrarMensaje("Selecciona una carpeta existente.", titulo, JOptionPane.ERROR_MESSAGE);
            return null;
        }
        return carpeta.toPath().toAbsolutePath();
    }

    /**
     * Ejecuta la operación de archivos fuera del hilo de eventos. El diálogo modal
     * bloquea la interacción con la ventana mientras dura el trabajo. {@code done}
     * vuelve al hilo de eventos para recargar, informar errores y reactivar los controles.
     */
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
                    mostrarMensaje(EXITO + "\n\n" + carpeta.toAbsolutePath(),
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
        JTextArea mensaje = crearTexto(restaurar ? "Guardando la copia previa y restaurando los datos…"
                : "Copiando materias, tareas y exámenes…", 2, 14);
        mensaje.setColumns(38);
        JProgressBar barra = new JProgressBar();
        barra.setIndeterminate(true);
        contenido.add(mensaje, BorderLayout.CENTER);
        contenido.add(barra, BorderLayout.SOUTH);
        dialogo.setContentPane(contenido);
        dialogo.pack();
        Pantalla.ajustarDialogo(dialogo);
        return dialogo;
    }

    private JScrollPane textoCopiable(String texto) {
        JTextArea ruta = new JTextArea(texto, 5, 42);
        ruta.setEditable(false);
        ruta.setLineWrap(true);
        ruta.setCaretPosition(0);
        JScrollPane desplazamiento = new JScrollPane(ruta);
        Window ventana = SwingUtilities.getWindowAncestor(this);
        if (ventana != null) {
            Dimension area = Pantalla.areaUtil(ventana).getSize();
            Dimension preferido = desplazamiento.getPreferredSize();
            desplazamiento.setPreferredSize(new Dimension(Math.min(preferido.width, area.width / 2),
                    Math.min(preferido.height, area.height / 3)));
        }
        return desplazamiento;
    }

    private void mostrarResultadoRestauracion(Path copiaPrevia, boolean vistaActualizada, String detalleVista) {
        String mensaje = vistaActualizada ? "Respaldo restaurado correctamente."
                : "Los datos se restauraron, pero no se pudo actualizar la vista. Reinicia StudyPlan.";
        String detalle = "Copia previa: " + copiaPrevia.toAbsolutePath();
        if (detalleVista != null) {
            detalle += "\n" + detalleVista;
        }
        mostrarMensaje(mensaje + "\n\n" + detalle, "Restauración",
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
        mostrarMensaje(mensaje, titulo, JOptionPane.ERROR_MESSAGE);
    }

    private void mostrarMensaje(String mensaje, String titulo, int tipo) {
        mostrarDialogo(new JOptionPane(textoCopiable(mensaje), tipo), titulo);
    }

    private void mostrarDialogo(JOptionPane contenido, String titulo) {
        JDialog dialogo = contenido.createDialog(this, titulo);
        try {
            Pantalla.ajustarDialogo(dialogo);
            dialogo.setVisible(true);
        } finally {
            dialogo.dispose();
        }
    }

    @FunctionalInterface
    private interface OperacionRespaldo {
        Path ejecutar() throws IOException;
    }
}
