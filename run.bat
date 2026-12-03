@echo off
rem Starts CampusCue. Data is kept in the data\ folder next to this file.
setlocal
cd /d "%~dp0"
if not exist CampusCue.jar call build.bat || exit /b 1
set "JAVA=java"
if defined JAVA_HOME set "JAVA=%JAVA_HOME%\bin\java"
"%JAVA%" -jar CampusCue.jar %*
