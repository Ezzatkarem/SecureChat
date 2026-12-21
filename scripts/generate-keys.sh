#!/bin/sh
# Generates the TLS keys for SecureChat (run once).
set -e
cd "$(dirname "$0")/.."
mkdir -p keys
keytool -genkeypair -alias securechat-server -keyalg RSA -keysize 2048 \
  -validity 365 -keystore keys/server.jks -storepass securechat -keypass securechat \
  -dname "CN=SecureChat Server, OU=IT431, O=FCI Luxor, C=EG"
keytool -exportcert -alias securechat-server -keystore keys/server.jks \
  -storepass securechat -file keys/server.crt
keytool -importcert -noprompt -alias securechat-server -file keys/server.crt \
  -keystore keys/client.jks -storepass securechat
echo "Done: keys/server.jks and keys/client.jks created."
