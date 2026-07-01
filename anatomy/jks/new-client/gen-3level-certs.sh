#!/bin/bash
set -e
PASS=changeit
DIR="$(cd "$(dirname "$0")/.." && pwd)"
cd "$DIR"

echo "=== 1. Generate new Root CA (preserving private key) ==="
keytool -genkeypair -alias new-root-ca -dname "CN=New PoC CA, O=PoC, L=NY, C=US" \
  -ext bc:c -keyalg RSA -keysize 2048 -validity 730 \
  -keystore new-client/root-ca.jks -storepass "$PASS" -keypass "$PASS" 2>/dev/null
keytool -exportcert -alias new-root-ca -keystore new-client/root-ca.jks -storepass "$PASS" -rfc -file new-client/root-ca.pem 2>/dev/null

echo "=== 2. Generate Intermediate CA and sign with new Root CA ==="
keytool -genkeypair -alias mq-intermediate -dname "CN=MQ Intermediate CA, O=PoC, L=NY, C=US" \
  -ext bc:c -keyalg RSA -keysize 2048 -validity 730 \
  -keystore new-client/intermediate-unsigned.jks -storepass "$PASS" -keypass "$PASS" 2>/dev/null
keytool -certreq -alias mq-intermediate -keystore new-client/intermediate-unsigned.jks -storepass "$PASS" -file new-client/intermediate.csr 2>/dev/null
keytool -gencert -alias new-root-ca -keystore new-client/root-ca.jks -storepass "$PASS" \
  -infile new-client/intermediate.csr -outfile new-client/intermediate.crt -rfc \
  -ext "bc:c" 2>/dev/null

# Import new root CA & signed intermediate into intermediate's JKS
keytool -importcert -alias new-root-ca -keystore new-client/intermediate-unsigned.jks -storepass "$PASS" -file new-client/root-ca.pem -noprompt 2>/dev/null
keytool -importcert -alias mq-intermediate -keystore new-client/intermediate-unsigned.jks -storepass "$PASS" -file new-client/intermediate.crt -noprompt 2>/dev/null
mv new-client/intermediate-unsigned.jks new-client/intermediate.jks

echo "=== 3. Generate New Leaf Client and sign with Intermediate ==="
keytool -genkeypair -alias newclient -dname "CN=newclient, O=PoC, L=NY, C=US" \
  -keyalg RSA -keysize 2048 -validity 730 \
  -keystore new-client/newclient-unsigned.jks -storepass "$PASS" -keypass "$PASS" 2>/dev/null
keytool -certreq -alias newclient -keystore new-client/newclient-unsigned.jks -storepass "$PASS" -file new-client/newclient.csr 2>/dev/null
keytool -gencert -alias mq-intermediate -keystore new-client/intermediate.jks -storepass "$PASS" \
  -infile new-client/newclient.csr -outfile new-client/newclient.crt -rfc 2>/dev/null

# Build JKS with full chain (leaf + intermediate + root) as trusted certs
keytool -importcert -alias new-root-ca -keystore new-client/newclient-unsigned.jks -storepass "$PASS" -file new-client/root-ca.pem -noprompt 2>/dev/null
keytool -importcert -alias mq-intermediate -keystore new-client/newclient-unsigned.jks -storepass "$PASS" -file new-client/intermediate.crt -noprompt 2>/dev/null
keytool -importcert -alias newclient -keystore new-client/newclient-unsigned.jks -storepass "$PASS" -file new-client/newclient.crt -noprompt 2>/dev/null
mv new-client/newclient-unsigned.jks new-client/newclient.jks

echo "=== 4. Add new Root CA + Intermediate to server.jks truststore ==="
keytool -importcert -alias new-root-ca -keystore server.jks -storepass "$PASS" -file new-client/root-ca.pem -noprompt 2>/dev/null
keytool -importcert -alias mq-intermediate -keystore server.jks -storepass "$PASS" -file new-client/intermediate.crt -noprompt 2>/dev/null

echo "=== 5. Import original MQ root CA into newclient.jks (needed to validate server cert) ==="
keytool -exportcert -alias ca -keystore client.jks -storepass "$PASS" -rfc -file new-client/orig-ca.pem 2>/dev/null
keytool -importcert -alias orig-ca -keystore new-client/newclient.jks -storepass "$PASS" -file new-client/orig-ca.pem -noprompt 2>/dev/null

echo "=== 6. Cleanup temp files ==="
rm -f new-client/intermediate.csr new-client/intermediate.crt new-client/newclient.csr new-client/newclient.crt new-client/root-ca.pem new-client/orig-ca.pem

echo ""
echo "=== Certificate Hierarchy ==="
echo "  new-root-ca (CN=New PoC CA)     [self-signed root]"
echo "       └── mq-intermediate (CN=MQ Intermediate CA)  [signed by root-ca]"
echo "              └── newclient (CN=newclient)          [signed by intermediate]"
echo ""
echo "=== Files ==="
echo "  new-client/newclient.jks   - leaf client (private key + intermediate + root as trusted)"
echo "  new-client/intermediate.jks - intermediate CA (private key + root as trusted)"
echo "  new-client/root-ca.jks     - root CA (private key)"
echo ""
echo "=== server.jks now trusts ==="
keytool -list -keystore server.jks -storepass "$PASS" 2>/dev/null | grep -E "Alias|ca|intermediate|root"
echo ""
echo "=== newclient.jks contents ==="
keytool -list -v -keystore new-client/newclient.jks -storepass "$PASS" 2>/dev/null | grep -E "Alias|Owner|Issuer|chain"
