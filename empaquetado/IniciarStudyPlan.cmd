@echo off
setlocal EnableExtensions DisableDelayedExpansion

pushd "%~dp0" || (
    echo No se pudo abrir la carpeta de StudyPlan.
    pause
    exit /b 1
)

set "JAVA_EXE="
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" set "JAVA_EXE=%JAVA_HOME%\bin\java.exe"
if not defined JAVA_EXE for %%J in (java.exe) do set "JAVA_EXE=%%~$PATH:J"
if not defined JAVA_EXE (
    echo No se encontro Java. Instala Java 17 o posterior y configuralo en PATH o JAVA_HOME.
    goto :error
)

if not exist "datos\." (
    mkdir "datos" || (
        echo No se pudo crear la carpeta datos. Abre StudyPlan desde una carpeta donde puedas escribir.
        goto :error
    )
)

"%JAVA_EXE%" -jar "StudyPlan.jar"
set "CODIGO=%ERRORLEVEL%"
if not "%CODIGO%"=="0" (
    echo.
    echo StudyPlan no pudo ejecutarse. Codigo de salida: %CODIGO%.
    pause
)
popd
exit /b %CODIGO%

:error
pause
popd
exit /b 1
