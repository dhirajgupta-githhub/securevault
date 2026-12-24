@echo off
cd /d "%~dp0"
if not exist lib mkdir lib
if not exist lib\sqlite-jdbc.jar (
  echo Downloading the SQLite driver...
  curl -fL -o lib\sqlite-jdbc.jar https://github.com/xerial/sqlite-jdbc/releases/download/3.50.3.0/sqlite-jdbc-3.50.3.0.jar
  if errorlevel 1 goto failed
)
javac -encoding UTF-8 -cp lib\sqlite-jdbc.jar -d out src\*.java
if errorlevel 1 goto failed
java -cp "out;lib\sqlite-jdbc.jar" SecureVault
if errorlevel 1 goto failed
exit /b 0

:failed
echo SecureVault could not start. Check the message above.
pause
exit /b 1
