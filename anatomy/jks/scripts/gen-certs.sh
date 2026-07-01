#!/bin/bash
set -e
PASS=changeit
DIR="$(cd "$(dirname "$0")/.." && pwd)"
cd "$DIR"

echo "=== 1. Generate CA ==="
keytool -genkeypair -alias ca -dname "CN=PoC CA, O=PoC, L=NY, C=US" \
  -ext bc:c -keyalg RSA -keysize 2048 -validity 730 \
  -keystore ca.jks -storepass "$PASS" -keypass "$PASS" 2>/dev/null
keytool -exportcert -alias ca -keystore ca.jks -storepass "$PASS" -rfc -file ca.pem 2>/dev/null

echo "=== 2. Generate Server Cert ==="
keytool -genkeypair -alias server -dname "CN=localhost, O=PoC, L=NY, C=US" \
  -keyalg RSA -keysize 2048 -validity 730 \
  -keystore server-unsigned.jks -storepass "$PASS" -keypass "$PASS" 2>/dev/null
keytool -certreq -alias server -keystore server-unsigned.jks -storepass "$PASS" -file server.csr 2>/dev/null
keytool -gencert -alias ca -keystore ca.jks -storepass "$PASS" \
  -infile server.csr -outfile server.crt -rfc \
  -ext "san=dns:localhost,ip:127.0.0.1" 2>/dev/null
keytool -importcert -alias ca -keystore server-unsigned.jks -storepass "$PASS" -file ca.pem -noprompt 2>/dev/null
keytool -importcert -alias server -keystore server-unsigned.jks -storepass "$PASS" -file server.crt -noprompt 2>/dev/null
mv server-unsigned.jks server.jks

echo "=== 3. Generate Client Cert ==="
keytool -genkeypair -alias client -dname "CN=client, O=PoC, L=NY, C=US" \
  -keyalg RSA -keysize 2048 -validity 730 \
  -keystore client-unsigned.jks -storepass "$PASS" -keypass "$PASS" 2>/dev/null
keytool -certreq -alias client -keystore client-unsigned.jks -storepass "$PASS" -file client.csr 2>/dev/null
keytool -gencert -alias ca -keystore ca.jks -storepass "$PASS" \
  -infile client.csr -outfile client.crt -rfc 2>/dev/null
keytool -importcert -alias ca -keystore client-unsigned.jks -storepass "$PASS" -file ca.pem -noprompt 2>/dev/null
keytool -importcert -alias client -keystore client-unsigned.jks -storepass "$PASS" -file client.crt -noprompt 2>/dev/null
mv client-unsigned.jks client.jks

echo "=== 4. Cleanup ==="
rm -f ca.jks ca.pem server.csr server.crt client.csr client.crt

echo ""
echo "=== Summary ==="
echo "server.jks : contains server private key + server cert + CA cert"
echo "client.jks : contains client private key + client cert + CA cert"
echo ""
echo "Client uses client.jks as BOTH keystore and truststore (single JKS)"
echo "Server uses server.jks as BOTH keystore and truststore (single JKS)"
