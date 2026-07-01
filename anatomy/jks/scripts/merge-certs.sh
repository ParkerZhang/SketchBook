#!/bin/bash
set -e
PASS=changeit
DIR="$(cd "$(dirname "$0")/.." && pwd)"
cd "$DIR"

TMPDIR=$(mktemp -d)
echo "Merging MQ and Kafka JKS files into a single combined.jks..."

# 1. Export entries from MQ client.jks
keytool -exportcert -alias ca -keystore client.jks -storepass "$PASS" -file "$TMPDIR/mq-ca.pem" -rfc 2>/dev/null
# Export private key entry by converting to PKCS12 first
keytool -importkeystore -srcalias client -srckeystore client.jks -srcstorepass "$PASS" \
  -srckeypass "$PASS" -destkeystore "$TMPDIR/mq-client.p12" -deststorepass "$PASS" \
  -deststoretype PKCS12 2>/dev/null

# 2. Export entries from Kafka kafka-client.jks
keytool -exportcert -alias ca -keystore kafka-client.jks -storepass "$PASS" -file "$TMPDIR/kafka-ca.pem" -rfc 2>/dev/null
keytool -importkeystore -srcalias kafkaclient -srckeystore kafka-client.jks -srcstorepass "$PASS" \
  -srckeypass "$PASS" -destkeystore "$TMPDIR/kafka-client.p12" -deststorepass "$PASS" \
  -deststoretype PKCS12 2>/dev/null

# 3. Create combined JKS
# Start by copying one PKCS12
cp "$TMPDIR/mq-client.p12" "$TMPDIR/combined.p12"

# Import Kafka client key entry into combined PKCS12
keytool -importkeystore -srckeystore "$TMPDIR/kafka-client.p12" -srcstorepass "$PASS" \
  -destkeystore "$TMPDIR/combined.p12" -deststorepass "$PASS" \
  -deststoretype PKCS12 -srcalias kafkaclient -destalias kafkaclient \
  -srcstoretype PKCS12 -noprompt 2>/dev/null

# Convert to JKS
keytool -importkeystore -srckeystore "$TMPDIR/combined.p12" -srcstorepass "$PASS" \
  -srcstoretype PKCS12 -destkeystore combined.jks -deststorepass "$PASS" \
  -deststoretype JKS 2>/dev/null

# Import MQ CA cert with unique alias
keytool -importcert -alias mq-ca -keystore combined.jks -storepass "$PASS" \
  -file "$TMPDIR/mq-ca.pem" -noprompt 2>/dev/null

# Import Kafka CA cert with unique alias
keytool -importcert -alias kafka-ca -keystore combined.jks -storepass "$PASS" \
  -file "$TMPDIR/kafka-ca.pem" -noprompt 2>/dev/null

# 4. Cleanup
rm -rf "$TMPDIR"

echo ""
echo "=== combined.jks contents ==="
keytool -list -keystore combined.jks -storepass "$PASS" 2>/dev/null
echo ""
echo "combined.jks contains:"
echo "  - client  (PrivateKeyEntry) - MQ client identity"
echo "  - kafkaclient (PrivateKeyEntry) - Kafka client identity"
echo "  - mq-ca   (trustedCertEntry) - MQ CA"
echo "  - kafka-ca (trustedCertEntry) - Kafka CA"
echo ""
echo "This single JKS can authenticate to both MQ and Kafka servers."
