@echo off
cd /d "%~dp0"
mvn exec:java -Dexec.mainClass="com.hospital.evacuation.Main"
pause
