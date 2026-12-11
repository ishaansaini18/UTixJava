@echo off
setlocal
cd /d "%~dp0"

if /i not "%TERM_PROGRAM%"=="vscode" (
    echo Run UTix from the VS Code integrated terminal.
    echo Open this project folder in VS Code and run: .\run-utix.cmd
    exit /b 1
)

if not exist "config.local.properties" (
    echo UTix database configuration is missing.
    echo Copy config.example.properties to config.local.properties and enter your local MySQL settings.
    exit /b 1
)

set "UTIX_JAVA_HOME="
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\javac.exe" set "UTIX_JAVA_HOME=%JAVA_HOME%"
if not defined UTIX_JAVA_HOME (
    for /d %%D in ("%ProgramFiles%\Java\jdk-*") do if exist "%%~fD\bin\javac.exe" set "UTIX_JAVA_HOME=%%~fD"
)
if not defined UTIX_JAVA_HOME (
    echo A JDK with javac was not found. Install JDK 21 or set JAVA_HOME.
    exit /b 1
)

set "UTIX_JAVAC=%UTIX_JAVA_HOME%\bin\javac.exe"
set "UTIX_JAVA=%UTIX_JAVA_HOME%\bin\java.exe"
set "UTIX_JDBC_JAR="
for %%F in (lib\mysql-connector-j*.jar) do if exist "%%~fF" set "UTIX_JDBC_JAR=%%~fF"
if not defined UTIX_JDBC_JAR (
    echo MySQL Connector/J was not found in the lib folder.
    exit /b 1
)

if not exist "out" mkdir "out"
set "UTIX_ANSI=1"
echo Compiling UTix...
"%UTIX_JAVAC%" --release 21 -cp "lib\*" -sourcepath src -d out src\utix\Main.java
if errorlevel 1 exit /b 1

echo Starting UTix in this VS Code terminal...
"%UTIX_JAVA%" --enable-native-access=ALL-UNNAMED -cp "out;lib\*" utix.Main
exit /b %ERRORLEVEL%
