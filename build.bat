@echo off
cd /d "%~dp0"
echo === Consti Styles wird gebaut ===
where java >nul 2>nul
if errorlevel 1 if not defined JAVA_HOME (
  echo Java wurde nicht gefunden. Bitte JDK 25 installieren und erneut starten.
  pause
  exit /b 1
)
call gradlew.bat build
if errorlevel 1 (
  echo.
  echo Build fehlgeschlagen. Bitte die Meldung oben kopieren.
  pause
  exit /b 1
)
if not exist dist mkdir dist
copy /y build\libs\consti-styles-*.jar dist\ >nul
echo.
echo Fertig. Die JAR liegt im Ordner "dist".
pause
