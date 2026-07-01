package mq;

import java.time.Duration;
import java.util.Collections;
import java.util.Properties;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;

public class KafkaClient {
    public static void main(String[] args) throws Exception {
        String bootstrapServers = "localhost:9092";
        String topic = "test-topic";
        String jksPath = System.getProperty("javax.net.ssl.keyStore");
        String jksPass = System.getProperty("javax.net.ssl.keyStorePassword");

        System.out.println("Connecting to: " + bootstrapServers);
        System.out.println("Using JKS: " + jksPath);

        // Common SSL config - single JKS as both keystore and truststore
        Properties sslProps = new Properties();
        sslProps.put("ssl.keystore.type", "JKS");
        sslProps.put("ssl.keystore.location", jksPath);
        sslProps.put("ssl.keystore.password", jksPass);
        sslProps.put("ssl.key.password", jksPass);
        sslProps.put("ssl.truststore.type", "JKS");
        sslProps.put("ssl.truststore.location", jksPath);
        sslProps.put("ssl.truststore.password", jksPass);

        // Producer
        Properties prodProps = new Properties();
        prodProps.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        prodProps.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        prodProps.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        prodProps.put("security.protocol", "SSL");
        prodProps.putAll(sslProps);

        KafkaProducer<String, String> producer = new KafkaProducer<>(prodProps);
        producer.send(new ProducerRecord<>(topic, "Hello from JKS-authenticated Kafka client!")).get();
        System.out.println("Produced message to topic: " + topic);

        // Consumer
        Properties consProps = new Properties();
        consProps.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        consProps.put(ConsumerConfig.GROUP_ID_CONFIG, "jks-poc-group");
        consProps.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        consProps.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        consProps.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        consProps.put("security.protocol", "SSL");
        consProps.putAll(sslProps);

        KafkaConsumer<String, String> consumer = new KafkaConsumer<>(consProps);
        consumer.subscribe(Collections.singletonList(topic));

        ConsumerRecords<String, String> records = consumer.poll(Duration.ofSeconds(5));
        for (ConsumerRecord<String, String> record : records) {
            System.out.println("Consumed: " + record.value());
        }

        producer.close();
        consumer.close();
        System.out.println("JKS authentication and messaging successful!");
    }
}
