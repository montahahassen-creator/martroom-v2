@echo off
cd /d "%~dp0..\backend"
set "JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-25.0.4.101-hotspot"
set "PATH=%JAVA_HOME%\bin;%PATH%"
"C:\Users\monta\Tools\apache-maven-3.10.2\bin\mvn.cmd" spring-boot:run
