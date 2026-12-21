#!/bin/sh
# Builds everything it needs and starts the SecureChat client.
# Works from any current directory; the project is found from this script's path.
set -e
cd "$(dirname "$0")/.."

if ! command -v javac >/dev/null 2>&1 && [ -n "$JAVA_HOME" ]; then
  PATH="$JAVA_HOME/bin:$PATH"
  export PATH
fi
if ! command -v javac >/dev/null 2>&1; then
  echo "Java JDK 17 or newer was not found. Install it from https://adoptium.net and run this again."
  exit 1
fi

mkdir -p keys
if [ ! -f keys/server.jks ]; then
  echo "Generating the TLS keys, first run only..."
  keytool -genkeypair -alias securechat-server -keyalg RSA -keysize 2048 \
    -validity 365 -keystore keys/server.jks -storepass securechat -keypass securechat \
    -dname "CN=SecureChat Server, OU=IT431, O=FCI Luxor, C=EG" >/dev/null
  keytool -exportcert -alias securechat-server -keystore keys/server.jks \
    -storepass securechat -file keys/server.crt >/dev/null
fi
if [ ! -f keys/client.jks ]; then
  keytool -importcert -noprompt -alias securechat-server -file keys/server.crt \
    -keystore keys/client.jks -storepass securechat >/dev/null
fi

echo "Compiling..."
mkdir -p target/classes
find src/main/java -name '*.java' > sources.txt
javac -encoding UTF-8 -d target/classes @sources.txt

echo "Starting the client..."
exec java -Djavax.net.ssl.trustStore=keys/client.jks -Djavax.net.ssl.trustStorePassword=securechat \
  -cp target/classes com.securechat.client.ClientGUI
