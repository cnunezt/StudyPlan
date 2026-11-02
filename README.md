# StudyPlan
Proyecto POO - StudyPlan Organizador académico 
Registrar materias, tareas, exámenes y fechas de entrega, con indicadores de avance y recordatorios dentro de la aplicación.
ODS 4: Educación de calidad.


StudyPlan/
├── src/
│   └── studyplan/
│       ├── Main.java
│       │
│       ├── modelo/
│       │   ├── Materia.java
│       │   ├── Tarea.java
│       │   ├── Examen.java
│       │   ├── Prioridad.java
│       │   └── EstadoTarea.java
│       │
│       ├── vista/
│       │   ├── VentanaPrincipal.java
│       │   ├── PanelDashboard.java
│       │   ├── PanelMaterias.java
│       │   ├── PanelTareas.java
│       │   ├── PanelExamenes.java
│       │   ├── PanelCalendario.java
│       │   ├── PanelRecordatorios.java
│       │   ├── PanelEstadisticas.java
│       │   ├── PanelConfiguracion.java       [opcional]
│       │   └── Estilos.java
│       │
│       ├── servicio/
│       │   ├── MateriaServicio.java
│       │   ├── TareaServicio.java
│       │   ├── ExamenServicio.java
│       │   ├── AgendaServicio.java
│       │   ├── EstadisticaServicio.java
│       │   └── RespaldoServicio.java         [opcional]
│       │
│       └── persistencia/
│           ├── MateriaArchivo.java
│           ├── TareaArchivo.java
│           ├── ExamenArchivo.java
│           ├── CsvUtil.java
│           └── ConfiguracionArchivo.java    [opcional]
│
├── datos/
│   ├── .gitkeep
│   ├── materias.csv                         [generado localmente]
│   ├── tareas.csv                           [generado localmente]
│   ├── examenes.csv                         [generado localmente]
│   └── configuracion.txt                    [opcional, local]
│
├── respaldos/                               [opcional, local]
├── bin/                                     [generado al compilar]
├── .gitignore
└── README.md