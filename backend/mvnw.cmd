@echo off
@REM Maven Wrapper for Windows — Dalchini Project
setlocal enabledelayedexpansion

set "BASEDIR=%~dp0"
set "WRAPPER_JAR=%BASEDIR%.mvn\wrapper\maven-wrapper.jar"

if defined JAVA_HOME (
    set "JAVA_CMD=%JAVA_HOME%\bin\java.exe"
) else (
    set "JAVA_CMD=java"
)

if not exist "%WRAPPER_JAR%" (
    echo Downloading Maven Wrapper...
    powershell -Command "& {(New-Object Net.WebClient).DownloadFile('https://repo.maven.apache.org/maven2/org/apache/maven/wrapper/maven-wrapper/3.3.2/maven-wrapper-3.3.2.jar', '%WRAPPER_JAR%')}"
)

set MAVEN_OPTS=-Dmaven.multiModuleProjectDirectory="%BASEDIR%"
"%JAVA_CMD%" %MAVEN_OPTS% -jar "%WRAPPER_JAR%" %*

endlocal
