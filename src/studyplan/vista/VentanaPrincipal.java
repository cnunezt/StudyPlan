package studyplan.vista;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Rectangle;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;

/** Coordina el menú y las pantallas de StudyPlan dentro de una sola ventana mediante tarjetas. */
public class VentanaPrincipal extends JFrame {

    private static final Color COLOR_MENU = new Color(25, 45, 75);
    private static final Color COLOR_SELECCION = new Color(45, 85, 135);
    private static final Color COLOR_FONDO = new Color(244, 247, 251);
    private static final Color COLOR_BLANCO = Color.WHITE;

    private final CardLayout distribucion = new CardLayout();
    private final JPanel contenido = new JPanel(distribucion);
    private JButton botonSeleccionado;
    private PanelDashboard panelDashboard;
    private PanelMaterias panelMaterias;
    private PanelTareas panelTareas;
    private PanelExamenes panelExamenes;
    private PanelCalendario panelCalendario;
    private PanelRecordatorios panelRecordatorios;
    private PanelEstadisticas panelEstadisticas;
    private PanelConfiguracion panelConfiguracion;

    /** Construye la interfaz y carga la vista de inicio. Debe crearse en el hilo de eventos de Swing. */
    public VentanaPrincipal() {
        super("StudyPlan — Organizador Académico");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        setResizable(true);

        contenido.setBackground(COLOR_FONDO);
        add(contenido, BorderLayout.CENTER);
        add(crearMenu(), BorderLayout.WEST);

        Rectangle area = Pantalla.areaUtil(this);
        int minimoAncho = Math.min(700, area.width);
        int minimoAlto = Math.min(480, area.height);
        setMinimumSize(new Dimension(minimoAncho, minimoAlto));
        int ancho = Math.min(1280, Math.max(minimoAncho, area.width * 85 / 100));
        int alto = Math.min(850, Math.max(minimoAlto, area.height * 88 / 100));
        setSize(ancho, alto);
        Pantalla.centrar(this, area, area);
    }

    private JScrollPane crearMenu() {
        JPanel menu = new JPanel(new BorderLayout(0, 28));
        menu.setBackground(COLOR_MENU);
        menu.setBorder(BorderFactory.createEmptyBorder(28, 18, 24, 18));

        JLabel marca = new JLabel("StudyPlan");
        marca.setFont(Estilos.fuente(Font.BOLD, 26));
        marca.setForeground(COLOR_BLANCO);
        menu.add(marca, BorderLayout.NORTH);

        JPanel botones = new JPanel(new GridLayout(0, 1, 0, 10));
        botones.setOpaque(false);
        String[] secciones = {
            "Inicio", "Materias", "Tareas", "Exámenes",
            "Calendario", "Recordatorios", "Estadísticas", "Configuración"
        };

        for (String seccion : secciones) {
            contenido.add(crearPanel(seccion), seccion);
            JButton boton = crearBoton(seccion);
            botones.add(boton);
            if (seccion.equals("Inicio")) {
                seleccionarSeccion(seccion, boton);
            }
        }

        menu.add(botones, BorderLayout.CENTER);
        JScrollPane desplazamiento = ContenidoDesplazable.crear(menu, false);
        desplazamiento.setOpaque(true);
        desplazamiento.setBackground(COLOR_MENU);
        desplazamiento.getViewport().setOpaque(true);
        desplazamiento.getViewport().setBackground(COLOR_MENU);
        desplazamiento.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        Dimension preferido = desplazamiento.getPreferredSize();
        int ancho = Math.max(220, preferido.width + desplazamiento.getVerticalScrollBar().getPreferredSize().width);
        desplazamiento.setPreferredSize(new Dimension(ancho, preferido.height));
        return desplazamiento;
    }

    private JButton crearBoton(String seccion) {
        JButton boton = new JButton(seccion);
        boton.setFont(Estilos.fuente(Font.PLAIN, 16));
        boton.setForeground(COLOR_BLANCO);
        boton.setBackground(COLOR_MENU);
        boton.setOpaque(true);
        boton.setHorizontalAlignment(SwingConstants.LEFT);
        boton.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        boton.addActionListener(evento -> seleccionarSeccion(seccion, boton));
        return boton;
    }

    private void seleccionarSeccion(String seccion, JButton boton) {
        if (botonSeleccionado != null) {
            botonSeleccionado.setBackground(COLOR_MENU);
        }
        botonSeleccionado = boton;
        botonSeleccionado.setBackground(COLOR_SELECCION);
        distribucion.show(contenido, seccion);
        if (seccion.equals("Inicio")) {
            panelDashboard.recargar();
        }
        if (seccion.equals("Calendario")) {
            panelCalendario.recargar();
        }
        if (seccion.equals("Recordatorios")) {
            panelRecordatorios.recargar();
        }
        if (seccion.equals("Estadísticas")) {
            panelEstadisticas.recargar();
        }
        if (seccion.equals("Tareas")) {
            panelTareas.recargar();
        }
        if (seccion.equals("Exámenes")) {
            panelExamenes.recargar();
        }
        if (seccion.equals("Configuración")) {
            panelConfiguracion.recargar();
        }
    }

    /**
     * Recarga todas las vistas académicas en el hilo de eventos, aunque alguna falle.
     *
     * @return si todas las vistas pudieron leer los datos restaurados
     */
    boolean recargarTrasRestaurar() {
        boolean actualizada = panelMaterias.recargarTrasRestaurar();
        actualizada &= panelTareas.recargarTrasRestaurar();
        actualizada &= panelExamenes.recargarTrasRestaurar();
        actualizada &= panelCalendario.cargarDatos();
        actualizada &= panelRecordatorios.cargarDatos();
        actualizada &= panelEstadisticas.cargarDatos();
        actualizada &= panelDashboard.cargarDatos();
        return actualizada;
    }

    /** Desactiva las operaciones de escritura de materias, tareas y exámenes durante esta sesión. */
    void bloquearEdicion() {
        panelMaterias.bloquearEdicion();
        panelTareas.bloquearEdicion();
        panelExamenes.bloquearEdicion();
    }

    private JPanel crearPanel(String seccion) {
        if (seccion.equals("Inicio")) {
            panelDashboard = new PanelDashboard();
            return panelDashboard;
        }
        if (seccion.equals("Estadísticas")) {
            panelEstadisticas = new PanelEstadisticas();
            return panelEstadisticas;
        }
        if (seccion.equals("Recordatorios")) {
            panelRecordatorios = new PanelRecordatorios();
            return panelRecordatorios;
        }
        if (seccion.equals("Calendario")) {
            panelCalendario = new PanelCalendario();
            return panelCalendario;
        }
        if (seccion.equals("Materias")) {
            panelMaterias = new PanelMaterias();
            return panelMaterias;
        }
        if (seccion.equals("Tareas")) {
            panelTareas = new PanelTareas();
            return panelTareas;
        }
        if (seccion.equals("Exámenes")) {
            panelExamenes = new PanelExamenes();
            return panelExamenes;
        }
        if (seccion.equals("Configuración")) {
            panelConfiguracion = new PanelConfiguracion();
            return panelConfiguracion;
        }
        throw new IllegalArgumentException("Sección desconocida: " + seccion);
    }
}
