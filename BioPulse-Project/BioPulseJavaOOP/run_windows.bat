@echo off
cd /d "%~dp0"
if not exist bin mkdir bin
dir /s /b src\*.java > sources.txt
javac -d bin @sources.txt
if %errorlevel% neq 0 (
    echo Compilation failed! Make sure the JDK is installed and javac is on PATH.
    pause
    exit /b
)
if "%1"=="--test" (
    java -cp bin tests.BioPulseTests
) else (
    java -cp bin ui.BioPulseApp %*
)
pause
