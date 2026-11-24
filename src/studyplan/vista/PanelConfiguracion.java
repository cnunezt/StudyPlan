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
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import studyplan.servicio.RespaldoServicio;
import studyplan.servicio.RespaldoServicio.RestauracionConCambiosException;

public class PanelConfiguracion extends JPanel {

    private static final Color COLOR_FONDO = new Color(244, 247, 251);
    private static final Color COLOR_TEXTO = new Color(35, 50, 70);
    private static final Color COLOR_ACENTO = new Color(45, 85, 135);
    private static final String EXITO = "Respaldo creado correctamente";

    private final RespaldoServicio respaldoServicio;
    private final JButton botonCrear = new JButton("Crear respaldo");
    private final JButton botonRestaurar = new JButton("Restaurar respaldo");
    private boolean restauracionBloqueada;

    public PanelConfiguracion() {
        this(new RespaldoServicio());
    }

    public PanelConfiguracion(RespaldoServicio respaldoServicio) {
        if (respaldoServicio == null) {
            throw new IllegalArgumentException("El servicio de respaldos es obligatorio.");
        }
        this.respaldoServicio = respaldoServicio;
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

        JTextArea explicacion = new JTextArea("El respaldo guarda tus materias, tareas y exámenes.");
        explicacion.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 16));
        explicacion.setForeground(COLOR_TEXTO);
        explicacion.setOpaque(false);
        explicacion.setEditable(false);
        explicacion.setLineWrap(true);
        explicacion.setWrapStyleWord(true);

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

        JPanel tarjeta = new JPanel(new BorderLayout(0, 12));
        tarjeta.setBackground(Color.WHITE);
        tarjeta.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        tarjeta.add(explicacion, BorderLayout.CENTER);
        tarjeta.add(acciones, BorderLayout.SOUTH);

        JPanel contenido = new JPanel(new BorderLayout());
        contenido.setOpaque(false);
        contenido.add(tarjeta, BorderLayout.NORTH);
        add(contenido, BorderLayout.CENTER);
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
