@echo off
setlocal
set SCRIPT_DIR=%~dp0
set JAR_FILE=%SCRIPT_DIR%target\droplink-1.0.0.jar

if not exist "%JAR_FILE%" (
    echo Packaged JAR not found at "%JAR_FILE%". Building with Maven...
    call mvn clean package -DskipTests
    if errorlevel 1 (
        echo Build failed. Ensure Java 25+ and Maven are installed.
        exit /b 1
    )
)

echo Launching DropLink...
java -jar "%JAR_FILE%"
endlocal
