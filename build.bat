@echo off
rem Builds CampusCue.jar using only the JDK (no Maven/Gradle needed).
setlocal
cd /d "%~dp0"
set "JAVAC=javac"
set "JARTOOL=jar"
if defined JAVA_HOME (
  set "JAVAC=%JAVA_HOME%\bin\javac"
  set "JARTOOL=%JAVA_HOME%\bin\jar"
)
if exist out rmdir /s /q out
mkdir out
rem Target Java 8 bytecode when the JDK supports --release, so the jar also runs on older Java.
set "REL=--release 8"
"%JAVAC%" --release 8 -version >nul 2>&1 || set "REL="
"%JAVAC%" %REL% -encoding UTF-8 -sourcepath src -d out src\campuscue\app\Main.java
if errorlevel 1 goto fail
rem copy images (logo, campus banner) into the jar
xcopy /s /q /y src\*.png out\ >nul
xcopy /s /q /y src\*.jpg out\ >nul
"%JARTOOL%" cfe CampusCue.jar campuscue.app.Main -C out .
if errorlevel 1 goto fail
echo.
echo Built CampusCue.jar  -  start it with run.bat
exit /b 0
:fail
echo.
echo Build failed. Install a JDK (8 or newer) and put javac on PATH or set JAVA_HOME.
exit /b 1
