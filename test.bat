@echo off
rem Compiles and runs the plain-Java test suite (blueprint section 12).
setlocal
cd /d "%~dp0"
set "JAVAC=javac"
set "JAVA=java"
if defined JAVA_HOME (
  set "JAVAC=%JAVA_HOME%\bin\javac"
  set "JAVA=%JAVA_HOME%\bin\java"
)
if exist out-test rmdir /s /q out-test
mkdir out-test
set "REL=--release 8"
"%JAVAC%" --release 8 -version >nul 2>&1 || set "REL="
"%JAVAC%" %REL% -encoding UTF-8 -sourcepath "src;test" -d out-test test\campuscue\CampusCueTests.java src\campuscue\app\Main.java
if errorlevel 1 exit /b 1
"%JAVA%" -cp out-test campuscue.CampusCueTests
