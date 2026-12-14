@echo off
cd /d "%~dp0"
echo Iniciando HospitalEvacuation JavaFX...
mvn javafx:run
if errorlevel 1 pause
