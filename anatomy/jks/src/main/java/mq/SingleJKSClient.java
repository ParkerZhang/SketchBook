package mq;

import java.io.FileInputStream;
import java.security.KeyStore;
import java.time.Duration;
import java.util.Collections;
import java.util.Properties;
import javax.jms.Connection;
import javax.jms.ConnectionFactory;
import javax.jms.DeliveryMode;
import javax.jms.Destination;
import javax.jms.Message;
import javax.jms.MessageConsumer;
import javax.jms.MessageProducer;
import javax.jms.Session;
import javax.jms.TextMessage;
import javax.net.ssl.KeyManager;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.TrustManagerFactory;
import org.apache.activemq.ActiveMQConnectionFactory;
import org.apache.activemq.broker.SslContext;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;

public class SingleJKSClient {

    public static void main(String[] args) throws Exception {
        if (args.length < 1) {
            System.err.println("Usage: SingleJKSClient <path-to-jks> [password]");
            System.exit(1);
        }
        String jksPath = args[0];
        String jksPass = args.length > 1 ? args[1] : "changeit";

        // Load key managers and trust managers from a single JKS
        KeyStore ks = KeyStore.getInstance("JKS");
        try (FileInputStream fis = new FileInputStream(jksPath)) {
            ks.load(fis, jksPass.toCharArray());
        }

        KeyManagerFactory kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        kmf.init(ks, jksPass.toCharArray());

        TrustManagerFactory tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        tmf.init(ks);

        // ========== MQ ==========
        System.out.println("=== Connecting to MQ using single JKS: " + jksPath + " ===");
        SslContext mqSsl = new SslContext(kmf.getKeyManagers(), tmf.getTrustManagers(), null);
        SslContext.setCurrentSslContext(mqSsl);

        ConnectionFactory mqFactory = new ActiveMQConnectionFactory("ssl://localhost:61617");
        try (Connection mqConn = mqFactory.createConnection()) {
            mqConn.start();
            Session session = mqConn.createSession(false, Session.AUTO_ACKNOWLEDGE);
            Destination dest = session.createQueue("TEST.QUEUE");

            MessageProducer producer = session.createProducer(dest);
            producer.setDeliveryMode(DeliveryMode.NON_PERSISTENT);
            TextMessage msg = session.createTextMessage("Hello from SingleJKSClient (MQ)!");
            producer.send(msg);
            System.out.println("MQ sent: " + msg.getText());

            MessageConsumer consumer = session.createConsumer(dest);
            Message received = consumer.receive(3000);
            if (received instanceof TextMessage) {
                System.out.println("MQ received: " + ((TextMessage) received).getText());
            }
            consumer.close();
            producer.close();
            session.close();
        }

        // ========== Kafka ==========
        System.out.println("\n=== Connecting to Kafka using single JKS: " + jksPath + " ===");
        String bootstrap = "localhost:9092";
        String topic = "test-topic";

        Properties sslProps = new Properties();
        sslProps.put("ssl.keystore.type", "JKS");
        sslProps.put("ssl.keystore.location", jksPath);
        sslProps.put("ssl.keystore.password", jksPass);
        sslProps.put("ssl.key.password", jksPass);
        sslProps.put("ssl.truststore.type", "JKS");
        sslProps.put("ssl.truststore.location", jksPath);
        sslProps.put("ssl.truststore.password", jksPass);

        Properties prodProps = new Properties();
        prodProps.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrap);
        prodProps.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        prodProps.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        prodProps.put("security.protocol", "SSL");
        prodProps.putAll(sslProps);

        KafkaProducer<String, String> kafkaProducer = new KafkaProducer<>(prodProps);
        kafkaProducer.send(new ProducerRecord<>(topic, "Hello from SingleJKSClient (Kafka)!")).get();
        System.out.println("Kafka produced to: " + topic);
        kafkaProducer.close();

        Properties consProps = new Properties();
        consProps.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrap);
        consProps.put(ConsumerConfig.GROUP_ID_CONFIG, "single-jks-group");
        consProps.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        consProps.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        consProps.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        consProps.put("security.protocol", "SSL");
        consProps.putAll(sslProps);

        KafkaConsumer<String, String> kafkaConsumer = new KafkaConsumer<>(consProps);
        kafkaConsumer.subscribe(Collections.singletonList(topic));
        ConsumerRecords<String, String> records = kafkaConsumer.poll(Duration.ofSeconds(5));
        for (ConsumerRecord<String, String> record : records) {
            System.out.println("Kafka consumed: " + record.value());
        }
        kafkaConsumer.close();

        System.out.println("\nSingle JKS client: both MQ and Kafka authentication successful!");
    }
}
