package mq;

import org.apache.activemq.broker.BrokerService;
import org.apache.activemq.broker.SslContext;

public class MQServer {
    public static void main(String[] args) throws Exception {
        BrokerService broker = new BrokerService();
        broker.setBrokerName("PoCBroker");
        broker.setPersistent(false);
        broker.setUseJmx(false);

        broker.addConnector("ssl://0.0.0.0:61617?needClientAuth=true&transport.needClientAuth=true");

        broker.start();
        System.out.println("MQ Server started on ssl://0.0.0.0:61617");
        System.out.println("Using JKS: " + System.getProperty("javax.net.ssl.keyStore"));

        Thread.sleep(Long.MAX_VALUE);
    }
}
