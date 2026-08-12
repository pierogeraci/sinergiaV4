package it.hndigee.zoon.api.config;

import ca.uhn.hl7v2.app.SimpleServer;
import ca.uhn.hl7v2.model.Message;
import ca.uhn.hl7v2.model.v25.message.ACK;
import ca.uhn.hl7v2.model.v25.segment.MSA;
import ca.uhn.hl7v2.parser.PipeParser;
import ca.uhn.hl7v2.protocol.ReceivingApplication;
import ca.uhn.hl7v2.protocol.ReceivingApplicationException;
import ca.uhn.hl7v2.validation.impl.ValidationContextFactory;
import it.hndigee.zoon.api.services.HL7ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.SmartLifecycle;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

@Configuration
public class MllpConfig {

    @Value("${mllp.port}")
    private int mllpPort;

    private final HL7ServiceImpl hl7Service;

    @Autowired
    public MllpConfig(HL7ServiceImpl hl7Service) {
        this.hl7Service = hl7Service;
    }

    @Bean
    public SimpleServer mllpServer() {
        PipeParser parser = new PipeParser();
        parser.setValidationContext(ValidationContextFactory.noValidation());
        SimpleServer server = new SimpleServer(mllpPort, parser.isLegacyMode());
        server.registerApplication("*", "*", new ReceivingApplicationAdapter(parser));

        return server;
    }

    @Bean
    public SmartLifecycle mllpServerLifecycle(SimpleServer server) {
        return new SmartLifecycle() {
            private boolean running = false;

            @Override
            public void start() {
                new Thread(() -> {
                    server.start();
                    running = true;
                }).start();
            }

            @Override
            public void stop() {
                server.stop();
                running = false;
            }

            @Override
            public boolean isRunning() {
                return running;
            }

            @Override
            public int getPhase() {
                return Integer.MAX_VALUE;
            }

            @Override
            public boolean isAutoStartup() {
                return true;
            }

            @Override
            public void stop(Runnable callback) {
                stop();
                callback.run();
            }
        };
    }

    private class ReceivingApplicationAdapter implements ReceivingApplication<Message> {
        private final PipeParser parser;

        public ReceivingApplicationAdapter(PipeParser parser) {
            this.parser = parser;
        }

        @Override
        public boolean canProcess(Message theIn) {
            return true;
        }

        @Override
        public Message processMessage(Message theMessage, Map<String, Object> theMetadata) throws ReceivingApplicationException {
            try {
                String hl7Message = parser.encode(theMessage);

                boolean userExists = (boolean) hl7Service.hl7mllp(hl7Message);

                ACK ackMessage = (ACK) theMessage.generateACK();

                MSA msa = ackMessage.getMSA();
                if (!userExists) {
                    msa.getAcknowledgmentCode().setValue("EA");
                } else {
                    msa.getAcknowledgmentCode().setValue("AA");
                }

                return ackMessage;
            } catch (Exception e) {
                try {
                    return theMessage.generateACK();
                } catch (Exception ex) {
                    throw new ReceivingApplicationException(ex);
                }
            }
        }
    }
}
