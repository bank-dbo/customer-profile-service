package ru.arman.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.KafkaListenerConfigurer;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import ru.arman.messaging.event.integration.CustomerMasterDataEvent;

@Configuration
public class KafkaConsumerConfig {
    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, CustomerMasterDataEvent>
    customerMasterDataKafkaListenerContainerFactory(
            ConsumerFactory<String, CustomerMasterDataEvent> consumerFactory
    ) {
        var factory =
                new ConcurrentKafkaListenerContainerFactory<String, CustomerMasterDataEvent>();

        factory.setConsumerFactory(consumerFactory);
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