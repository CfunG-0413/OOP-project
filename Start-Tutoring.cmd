@echo off
setlocal EnableExtensions DisableDelayedExpansion
set "mode=%~1"
if not defined mode set "mode=gui"
if not "%~2"=="" goto usage
if /i "%mode%"=="gui" goto start
if /i "%mode%"=="setup-admin" goto start
if /i "%mode%"=="test" goto start
if /i "%mode%"=="demo" goto start
:usage
echo Usage: Start-Tutoring.cmd [gui ^| setup-admin ^| test ^| demo]
exit /b 2

:start
pushd "%~dp0" || exit /b 1
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\javac.exe" goto checkVersion
rem Ask javac for its real JDK directory. This also works with Windows javapath shims.
set "JAVA_HOME="
for /f "tokens=1,2,*" %%A in ('javac.exe -J-XshowSettings:properties -version 2^>^&1') do if "%%A"=="java.home" set "JAVA_HOME=%%C"
:checkVersion
if not defined JAVA_HOME goto needJdk
if not exist "%JAVA_HOME%\bin\javac.exe" goto needJdk
if not exist "%JAVA_HOME%\release" goto needJdk
set "jdkVersion="
for /f "usebackq tokens=1,2 delims==" %%A in ("%JAVA_HOME%\release") do if "%%A"=="JAVA_VERSION" set "jdkVersion=%%~B"
if not defined jdkVersion goto needJdk
for /f "tokens=1 delims=.-+" %%V in ("%jdkVersion%") do if %%V LSS 21 goto needJdk

if /i "%mode%"=="setup-admin" goto admin
if /i "%mode%"=="demo" goto demo
if /i "%mode%"=="test" goto test
call .\mvnw.cmd javafx:run
goto finish

:test
call .\mvnw.cmd test
goto finish

:admin
if not exist "target\setup\" mkdir "target\setup"
"%JAVA_HOME%\bin\javac.exe" --release 21 -encoding UTF-8 -sourcepath "src\main\java" -d "target\setup" "src\main\java\edu\sit\tutoring\AdminSetup.java"
if errorlevel 1 goto finish
"%JAVA_HOME%\bin\java.exe" -cp "target\setup" edu.sit.tutoring.AdminSetup
goto finish

:demo
if not exist "target\demo\" mkdir "target\demo"
"%JAVA_HOME%\bin\javac.exe" --release 21 -encoding UTF-8 -sourcepath "src\main\java" -d "target\demo" "src\main\java\oopproject\Main.java"
if errorlevel 1 goto finish
cd "target\demo" || goto finish
"%JAVA_HOME%\bin\java.exe" -cp . oopproject.Main
goto finish

:needJdk
echo Install a Windows x64 JDK 21 or later. Set JAVA_HOME to its installation folder
echo or add its bin folder to PATH, then reopen the launcher.
set "result=1"
goto done

:finish
set "result=%errorlevel%"
:done
popd
if not "%result%"=="0" if "%~1"=="" pause
exit /b %result%
