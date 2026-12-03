@echo off
rem Quita SURA de esta PC. Ver instalar-sura.ps1.
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0instalar-sura.ps1" -Desinstalar
pause
