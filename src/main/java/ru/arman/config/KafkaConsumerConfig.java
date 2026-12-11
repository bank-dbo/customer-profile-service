package ru.arman.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.KafkaListenerConfigurer;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.support.serializer.ErrorHandlingDeserializer;
import org.springframework.kafka.support.serializer.JacksonJsonDeserializer;
import org.springframework.kafka.common.serialization.StringDeserializer;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import ru.arman.messaging.event.integration.CustomerMasterDataEvent;

import java.util.HashMap;
import java.util.Map;

@Configuration
public class KafkaConsumerConfig {

    @Bean
    public ConsumerFactory<String, CustomerMasterDataEvent> customerMasterDataConsumerFactory(
            @Value("${spring.kafka.bootstrap-servers}") String bootstrapServers
    ) {
        Map<String, Object> consumerProperties = new HashMap<>();
        consumerProperties.put("bootstrap.servers", bootstrapServers);
        consumerProperties.put("group.id", "customer-profile-service");
        consumerProperties.put("auto.offset.reset", "earliest");
        consumerProperties.put("enable.auto.commit", false);
        consumerProperties.put("key.deserializer", StringDeserializer.class);
        consumerProperties.put("value.deserializer", ErrorHandlingDeserializer.class);
        consumerProperties.put(
                ErrorHandlingDeserializer.VALUE_DESERIALIZER_CLASS,
                JacksonJsonDeserializer.class
        );
        consumerProperties.put(
                "spring.json.value.default.type",
                CustomerMasterDataEvent.class.getName()
        );
        consumerProperties.put("spring.json.use.type.headers", false);
        consumerProperties.put("spring.json.trusted.packages", "ru.arman");

        return new DefaultKafkaConsumerFactory<>(consumerProperties);
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, CustomerMasterDataEvent>
    customerMasterDataKafkaListenerContainerFactory(
            ConsumerFactory<String, CustomerMasterDataEvent> customerMasterDataConsumerFactory
    ) {
        var factory =
                new ConcurrentKafkaListenerContainerFactory<String, CustomerMasterDataEvent>();

        factory.setConsumerFactory(customerMasterDataConsumerFactory);
        factory.getContainerProperties().setObservationEnabled(true);

        return factory;
    }

    @Bean
    public LocalValidatorFactoryBean kafkaValidator() {
        return new LocalValidatorFactoryBean();
    }

    @Bean
    public KafkaListenerConfigurer kafkaListenerConfigurer(
            LocalValidatorFactoryBean kafkaValidator
    ) {
        return registrar -> registrar.setValidator(kafkaValidator);
    }
}
