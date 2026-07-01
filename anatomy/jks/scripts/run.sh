#!/bin/bash
set -e
DIR="$(cd "$(dirname "$0")/.." && pwd)"
cd "$DIR"

# Build first if needed
if [ ! -d "$DIR/target/classes" ]; then
    ./mvnw compile -q
fi

# Build classpath from Maven target and local repository
CP="$DIR/target/classes"
for jar in $(find "$HOME/.m2/repository" -name "*.jar" 2>/dev/null); do
    CP="$CP:$jar"
done

case "$1" in
  mq-server)
    java -Djavax.net.debug=ssl:handshake \
         -Djavax.net.ssl.keyStore="$DIR/server.jks" \
         -Djavax.net.ssl.keyStorePassword=changeit \
         -Djavax.net.ssl.trustStore="$DIR/server.jks" \
         -Djavax.net.ssl.trustStorePassword=changeit \
         -cp "$CP" mq.MQServer
    ;;
  mq-client)
    java -Djavax.net.debug=ssl:handshake \
         -Djavax.net.ssl.keyStore="$DIR/client.jks" \
         -Djavax.net.ssl.keyStorePassword=changeit \
         -Djavax.net.ssl.trustStore="$DIR/client.jks" \
         -Djavax.net.ssl.trustStorePassword=changeit \
         -cp "$CP" mq.MQClient
    ;;
  kafka-server)
    java -Djavax.net.debug=ssl:handshake \
         -Djavax.net.ssl.keyStore="$DIR/kafka-server.jks" \
         -Djavax.net.ssl.keyStorePassword=changeit \
         -Djavax.net.ssl.trustStore="$DIR/kafka-server.jks" \
         -Djavax.net.ssl.trustStorePassword=changeit \
         -cp "$CP" mq.KafkaServer
    ;;
  kafka-client)
    java -Djavax.net.debug=ssl:handshake \
         -Djavax.net.ssl.keyStore="$DIR/kafka-client.jks" \
         -Djavax.net.ssl.keyStorePassword=changeit \
         -Djavax.net.ssl.trustStore="$DIR/kafka-client.jks" \
         -Djavax.net.ssl.trustStorePassword=changeit \
         -cp "$CP" mq.KafkaClient
    ;;
  combined-client)
    java -Djavax.net.debug=ssl:handshake \
         -Dmq.keystore="$DIR/client.jks" \
         -Dkafka.keystore="$DIR/kafka-client.jks" \
         -cp "$CP" mq.CombinedClient
    ;;
  mq-client-3level)
    java -Djavax.net.debug=ssl:handshake \
         -Djavax.net.ssl.keyStore="$DIR/new-client/newclient.jks" \
         -Djavax.net.ssl.keyStorePassword=changeit \
         -Djavax.net.ssl.trustStore="$DIR/new-client/newclient.jks" \
         -Djavax.net.ssl.trustStorePassword=changeit \
         -cp "$CP" mq.MQClient3
    ;;
  single-jks-client)
    JKS="${2:-$DIR/combined.jks}"
    java -Djavax.net.debug=ssl:handshake \
         -cp "$CP" mq.SingleJKSClient "$JKS"
    ;;
  *)
    echo "Usage: $0 {mq-server|mq-client|mq-client-3level|kafka-server|kafka-client|combined-client|single-jks-client [jks-path]}"
    exit 1
    ;;
esac
