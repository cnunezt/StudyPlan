# StudyPlan
Proyecto POO - StudyPlan Organizador académico 
Registrar materias, tareas, exámenes y fechas de entrega, con indicadores de avance y recordatorios dentro de la aplicación.
ODS 4: Educación de calidad.

## Empaquetado para Windows

### Distribución con Java incluido

Ejecuta este comando en PowerShell desde la raíz del repositorio.

```powershell
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File .\EmpaquetarStudyPlanWindows.ps1
```

El script usa `jpackage` del JDK 27.0.1.0.3 y genera
`dist-windows/StudyPlan/StudyPlan.exe` con Java 27.0.1.0.3 para Windows x64
(`x86_64`). La carpeta `datos/` empieza vacía y se usa junto a `StudyPlan.exe`
también al abrirlo desde un acceso directo. Si el destino ya existe, indica
otro con `-Distribucion .\dist-windows\StudyPlan-nuevo`. Puedes elegir el JDK
de compilación con `-Jdk`. La versión y arquitectura del Java incluido figuran
en `LEEME.txt` dentro de la distribución.

Copia o comprime la carpeta completa `StudyPlan`, con sus subcarpetas. Si
la comprimes, extráela completa antes de abrir `StudyPlan.exe`. Colócala en
una ubicación con permiso de escritura, por ejemplo, Documentos.

### Distribución JAR

Ejecuta el siguiente comando en PowerShell desde la raíz del repositorio.

```powershell
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File .\EmpaquetarStudyPlan.ps1
```

El script usa el JDK de `C:\Program Files\Java\jdk-27.0.1.0.3` y genera
`dist/StudyPlan.jar`, `dist/IniciarStudyPlan.cmd`, `dist/LEEME.txt` y la carpeta
`dist/datos/`. Compila en una carpeta temporal dentro de `out/`. Puedes indicar
otro JDK con `-Jdk` y otra carpeta de distribución con `-Distribucion`.
La directiva de ejecución del comando se aplica solo a ese proceso de PowerShell.

Abre `dist/IniciarStudyPlan.cmd` para iniciar la aplicación. Este paquete
requiere Java 17 o posterior y debe extraerse en una carpeta donde se pueda
escribir. Al volver a empaquetar se conservan los datos y los respaldos
existentes en la distribución.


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
