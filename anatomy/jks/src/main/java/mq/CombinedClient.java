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

public class CombinedClient {

    private static KeyManager[] loadKeyManagers(String jksPath, String password) throws Exception {
        KeyStore ks = KeyStore.getInstance("JKS");
        try (FileInputStream fis = new FileInputStream(jksPath)) {
            ks.load(fis, password.toCharArray());
        }
        KeyManagerFactory kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        kmf.init(ks, password.toCharArray());
        return kmf.getKeyManagers();
    }

    private static TrustManager[] loadTrustManagers(String jksPath, String password) throws Exception {
        KeyStore ts = KeyStore.getInstance("JKS");
        try (FileInputStream fis = new FileInputStream(jksPath)) {
            ts.load(fis, password.toCharArray());
        }
        TrustManagerFactory tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        tmf.init(ts);
        return tmf.getTrustManagers();
    }

    private static Properties sslProps(String jksPath, String jksPass) {
        Properties p = new Properties();
        p.put("ssl.keystore.type", "JKS");
        p.put("ssl.keystore.location", jksPath);
        p.put("ssl.keystore.password", jksPass);
        p.put("ssl.key.password", jksPass);
        p.put("ssl.truststore.type", "JKS");
        p.put("ssl.truststore.location", jksPath);
        p.put("ssl.truststore.password", jksPass);
        return p;
    }

    public static void main(String[] args) throws Exception {
        String mqJks = System.getProperty("mq.keystore", "client.jks");
        String kafkaJks = System.getProperty("kafka.keystore", "kafka-client.jks");
        String jksPass = "changeit";

        // ========== MQ ==========
        System.out.println("=== Connecting to MQ ===");
        System.out.println("Using JKS: " + mqJks);

        SslContext mqSsl = new SslContext(
            loadKeyManagers(mqJks, jksPass),
            loadTrustManagers(mqJks, jksPass),
            null);
        SslContext.setCurrentSslContext(mqSsl);

        ConnectionFactory mqFactory = new ActiveMQConnectionFactory("ssl://localhost:61617");
        try (Connection mqConn = mqFactory.createConnection()) {
            mqConn.start();
            Session session = mqConn.createSession(false, Session.AUTO_ACKNOWLEDGE);
            Destination dest = session.createQueue("TEST.QUEUE");

            MessageProducer producer = session.createProducer(dest);
            producer.setDeliveryMode(DeliveryMode.NON_PERSISTENT);
            TextMessage msg = session.createTextMessage("Hello from CombinedClient (MQ)!");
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
        System.out.println("\n=== Connecting to Kafka ===");
        System.out.println("Using JKS: " + kafkaJks);

        String bootstrap = "localhost:9092";
        String topic = "test-topic";
        Properties kafkaSsl = sslProps(kafkaJks, jksPass);

        Properties prodProps = new Properties();
        prodProps.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrap);
        prodProps.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        prodProps.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        prodProps.put("security.protocol", "SSL");
        prodProps.putAll(kafkaSsl);

        KafkaProducer<String, String> kafkaProducer = new KafkaProducer<>(prodProps);
        kafkaProducer.send(new ProducerRecord<>(topic, "Hello from CombinedClient (Kafka)!")).get();
        System.out.println("Kafka produced to: " + topic);
        kafkaProducer.close();

        Properties consProps = new Properties();
        consProps.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrap);
        consProps.put(ConsumerConfig.GROUP_ID_CONFIG, "combined-client-group");
        consProps.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        consProps.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        consProps.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        consProps.put("security.protocol", "SSL");
        consProps.putAll(kafkaSsl);

        KafkaConsumer<String, String> kafkaConsumer = new KafkaConsumer<>(consProps);
        kafkaConsumer.subscribe(Collections.singletonList(topic));
        ConsumerRecords<String, String> records = kafkaConsumer.poll(Duration.ofSeconds(5));
        for (ConsumerRecord<String, String> record : records) {
            System.out.println("Kafka consumed: " + record.value());
        }
        kafkaConsumer.close();

        System.out.println("\nCombined client: both MQ and Kafka authentication successful!");
    }
}
