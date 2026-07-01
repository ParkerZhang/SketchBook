package mq;

import java.io.FileOutputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.UUID;
import kafka.server.KafkaConfig;

public class KafkaServer {
    public static void main(String[] args) throws Exception {
        Path tmpDir = Files.createTempDirectory("kafka-poc-");
        String logDir = tmpDir.resolve("logs").toString();
        String clusterId = UUID.randomUUID().toString();

        Properties configProps = new Properties();
        configProps.put("process.roles", "broker,controller");
        configProps.put("node.id", "1");
        configProps.put("controller.quorum.voters", "1@localhost:9093");
        configProps.put("listeners", "SSL://localhost:9092,CONTROLLER://localhost:9093");
        configProps.put("advertised.listeners", "SSL://localhost:9092");
        configProps.put("listener.security.protocol.map", "SSL:SSL,CONTROLLER:SSL");
        configProps.put("controller.listener.names", "CONTROLLER");
        configProps.put("inter.broker.listener.name", "SSL");
        configProps.put("log.dirs", logDir);
        configProps.put("num.partitions", "1");
        configProps.put("offsets.topic.replication.factor", "1");
        configProps.put("transaction.state.log.replication.factor", "1");
        configProps.put("transaction.state.log.min.isr", "1");

        String jksPath = System.getProperty("javax.net.ssl.keyStore");
        String jksPass = System.getProperty("javax.net.ssl.keyStorePassword");
        configProps.put("ssl.keystore.type", "JKS");
        configProps.put("ssl.keystore.location", jksPath);
        configProps.put("ssl.keystore.password", jksPass);
        configProps.put("ssl.key.password", jksPass);
        configProps.put("ssl.truststore.type", "JKS");
        configProps.put("ssl.truststore.location", jksPath);
        configProps.put("ssl.truststore.password", jksPass);
        configProps.put("ssl.client.auth", "required");

        // Write properties to temp file for StorageTool
        Path propsFile = tmpDir.resolve("server.properties");
        try (FileOutputStream fos = new FileOutputStream(propsFile.toFile())) {
            configProps.store(fos, null);
        }

        // Format storage using StorageTool.execute() - returns exit code, no System.exit()
        String[] formatArgs = {"format", "-c", propsFile.toString(), "-t", clusterId, "--ignore-formatted"};
        int exitCode = kafka.tools.StorageTool.execute(formatArgs, System.out);
        if (exitCode != 0) {
            System.err.println("StorageTool format failed with exit code: " + exitCode);
            System.exit(1);
        }

        // Start Kafka server
        KafkaConfig config = new KafkaConfig(configProps);
        kafka.server.KafkaRaftServer server = new kafka.server.KafkaRaftServer(
            config, org.apache.kafka.common.utils.Time.SYSTEM);
        server.startup();

        System.out.println("Kafka Server started on SSL://localhost:9092");
        System.out.println("Using JKS: " + jksPath);
        System.out.println("Cluster ID: " + clusterId);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("Shutting down Kafka server...");
            server.shutdown();
        }));

        Thread.sleep(Long.MAX_VALUE);
    }
}
