@echo off
setlocal

set "APP_HOME=%~dp0"
set "APP_HOME=%APP_HOME:~0,-1%"

set DEFAULT_JVM_OPTS=

if not defined ANDROID_HOME (
  if exist "%LOCALAPPDATA%\Android\Sdk" (
    set "ANDROID_HOME=%LOCALAPPDATA%\Android\Sdk"
  )
)
if not defined ANDROID_SDK_ROOT (
  set "ANDROID_SDK_ROOT=%ANDROID_HOME%"
)

if defined JAVA_HOME (
  set "JAVA_EXE=%JAVA_HOME%\bin\java.exe"
) else if exist "%LOCALAPPDATA%\Android\Studio\jbr\bin\java.exe" (
  set "JAVA_EXE=%LOCALAPPDATA%\Android\Studio\jbr\bin\java.exe"
) else if exist "%ProgramFiles%\Android\Android Studio\jbr\bin\java.exe" (
  set "JAVA_EXE=%ProgramFiles%\Android\Android Studio\jbr\bin\java.exe"
) else (
  set "JAVA_EXE=java.exe"
)

"%JAVA_EXE%" %DEFAULT_JVM_OPTS% -classpath "%APP_HOME%\gradle\wrapper\gradle-wrapper.jar" org.gradle.wrapper.GradleWrapperMain %*
