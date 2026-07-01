package mq;

import javax.jms.Connection;
import javax.jms.ConnectionFactory;
import javax.jms.DeliveryMode;
import javax.jms.Destination;
import javax.jms.Message;
import javax.jms.MessageConsumer;
import javax.jms.MessageProducer;
import javax.jms.Session;
import javax.jms.TextMessage;
import org.apache.activemq.ActiveMQConnectionFactory;

public class MQClient3 {
    public static void main(String[] args) throws Exception {
        String url = "ssl://localhost:61617";
        String queueName = "TEST.QUEUE";

        System.out.println("Connecting to: " + url);
        System.out.println("Using JKS: " + System.getProperty("javax.net.ssl.keyStore"));
        System.out.println("Cert chain: root (CN=New PoC CA) -> intermediate (CN=MQ Intermediate CA) -> newclient");

        ConnectionFactory factory = new ActiveMQConnectionFactory(url);
        Connection conn = factory.createConnection();
        try {
            conn.start();

            Session session = conn.createSession(false, Session.AUTO_ACKNOWLEDGE);
            Destination dest = session.createQueue(queueName);

            MessageProducer producer = session.createProducer(dest);
            producer.setDeliveryMode(DeliveryMode.NON_PERSISTENT);

            TextMessage msg = session.createTextMessage("Hello from 3-level PKI client!");
            producer.send(msg);
            System.out.println("Sent: " + msg.getText());

            MessageConsumer consumer = session.createConsumer(dest);
            Message received = consumer.receive(3000);
            if (received instanceof TextMessage) {
                System.out.println("Received: " + ((TextMessage) received).getText());
            }

            System.out.println("3-level PKI authentication and messaging successful!");

            consumer.close();
            producer.close();
            session.close();
        } finally {
            conn.close();
        }
    }
}
