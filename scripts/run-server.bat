@echo off
setlocal
cd /d "%~dp0.."

set "JAVAC=javac"
set "JAVA=java"
set "KEYTOOL=keytool"
where javac >nul 2>nul || if exist "%JAVA_HOME%\bin\javac.exe" set "JAVAC=%JAVA_HOME%\bin\javac.exe"
where java >nul 2>nul || if exist "%JAVA_HOME%\bin\java.exe" set "JAVA=%JAVA_HOME%\bin\java.exe"
where keytool >nul 2>nul || if exist "%JAVA_HOME%\bin\keytool.exe" set "KEYTOOL=%JAVA_HOME%\bin\keytool.exe"
if "%JAVAC%"=="javac" (
  for /d %%D in ("%ProgramFiles%\Eclipse Adoptium\jdk*" "%ProgramFiles%\Java\jdk*" "%ProgramFiles%\Microsoft\jdk*") do (
    if exist "%%D\bin\javac.exe" (
      set "JAVAC=%%D\bin\javac.exe"
      set "JAVA=%%D\bin\java.exe"
      set "KEYTOOL=%%D\bin\keytool.exe"
    )
  )
)

if not exist "keys" mkdir "keys"
if not exist "keys\server.jks" (
  echo Generating the TLS keys, first run only...
  "%KEYTOOL%" -genkeypair -alias securechat-server -keyalg RSA -keysize 2048 -validity 365 -keystore "keys\server.jks" -storepass securechat -keypass securechat -dname "CN=SecureChat Server, OU=IT431, O=FCI Luxor, C=EG" >nul
  if errorlevel 1 goto nojava
  "%KEYTOOL%" -exportcert -alias securechat-server -keystore "keys\server.jks" -storepass securechat -file "keys\server.crt" >nul
)
if not exist "keys\client.jks" (
  "%KEYTOOL%" -importcert -noprompt -alias securechat-server -file "keys\server.crt" -keystore "keys\client.jks" -storepass securechat >nul
  if errorlevel 1 goto nojava
)

echo Compiling...
if not exist "target\classes" mkdir "target\classes"
dir /s /b "src\main\java\*.java" > sources.txt
"%JAVAC%" -encoding UTF-8 -d "target\classes" @sources.txt
if errorlevel 1 goto fail

echo Starting the server on port 5555...
"%JAVA%" -Djavax.net.ssl.keyStore=keys\server.jks -Djavax.net.ssl.keyStorePassword=securechat -cp target\classes com.securechat.server.ChatServer 5555
pause
exit /b 0

:nojava
echo.
echo Java JDK 17 or newer was not found. Install it from https://adoptium.net and run this again.
pause
exit /b 1

:fail
echo.
echo Compile failed. Read the errors above.
pause
exit /b 1
