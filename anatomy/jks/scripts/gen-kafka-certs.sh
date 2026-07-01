#!/bin/bash
set -e
PASS=changeit
DIR="$(cd "$(dirname "$0")/.." && pwd)"
cd "$DIR"

echo "=== 1. Generate Kafka CA ==="
keytool -genkeypair -alias ca -dname "CN=Kafka PoC CA, O=PoC, L=NY, C=US" \
  -ext bc:c -keyalg RSA -keysize 2048 -validity 730 \
  -keystore kafka-ca.jks -storepass "$PASS" -keypass "$PASS" 2>/dev/null
keytool -exportcert -alias ca -keystore kafka-ca.jks -storepass "$PASS" -rfc -file kafka-ca.pem 2>/dev/null

echo "=== 2. Generate Kafka Server Cert ==="
keytool -genkeypair -alias kafkaserver -dname "CN=localhost, O=PoC, L=NY, C=US" \
  -keyalg RSA -keysize 2048 -validity 730 \
  -keystore kafka-server-unsigned.jks -storepass "$PASS" -keypass "$PASS" 2>/dev/null
keytool -certreq -alias kafkaserver -keystore kafka-server-unsigned.jks -storepass "$PASS" -file kafka-server.csr 2>/dev/null
keytool -gencert -alias ca -keystore kafka-ca.jks -storepass "$PASS" \
  -infile kafka-server.csr -outfile kafka-server.crt -rfc \
  -ext "san=dns:localhost,ip:127.0.0.1" 2>/dev/null
keytool -importcert -alias ca -keystore kafka-server-unsigned.jks -storepass "$PASS" -file kafka-ca.pem -noprompt 2>/dev/null
keytool -importcert -alias kafkaserver -keystore kafka-server-unsigned.jks -storepass "$PASS" -file kafka-server.crt -noprompt 2>/dev/null
mv kafka-server-unsigned.jks kafka-server.jks

echo "=== 3. Generate Kafka Client Cert ==="
keytool -genkeypair -alias kafkaclient -dname "CN=kafkaclient, O=PoC, L=NY, C=US" \
  -keyalg RSA -keysize 2048 -validity 730 \
  -keystore kafka-client-unsigned.jks -storepass "$PASS" -keypass "$PASS" 2>/dev/null
keytool -certreq -alias kafkaclient -keystore kafka-client-unsigned.jks -storepass "$PASS" -file kafka-client.csr 2>/dev/null
keytool -gencert -alias ca -keystore kafka-ca.jks -storepass "$PASS" \
  -infile kafka-client.csr -outfile kafka-client.crt -rfc 2>/dev/null
keytool -importcert -alias ca -keystore kafka-client-unsigned.jks -storepass "$PASS" -file kafka-ca.pem -noprompt 2>/dev/null
keytool -importcert -alias kafkaclient -keystore kafka-client-unsigned.jks -storepass "$PASS" -file kafka-client.crt -noprompt 2>/dev/null
mv kafka-client-unsigned.jks kafka-client.jks

echo "=== 4. Cleanup ==="
rm -f kafka-ca.jks kafka-ca.pem kafka-server.csr kafka-server.crt kafka-client.csr kafka-client.crt

echo ""
echo "=== Summary ==="
echo "kafka-server.jks : contains server private key + server cert + CA cert"
echo "kafka-client.jks : contains client private key + client cert + CA cert"
echo ""
echo "Client uses kafka-client.jks as BOTH keystore and truststore (single JKS)"
echo "Server uses kafka-server.jks as BOTH keystore and truststore (single JKS)"
