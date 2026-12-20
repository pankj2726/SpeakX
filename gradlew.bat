@echo off
setlocal
set "_JAVA=java.exe"
if defined JAVA_HOME set "_JAVA=%JAVA_HOME%\bin\java.exe"
"%_JAVA%" -classpath "%~dp0gradle\wrapper\gradle-wrapper.jar" org.gradle.wrapper.GradleWrapperMain %*
exit /b %errorlevel%
