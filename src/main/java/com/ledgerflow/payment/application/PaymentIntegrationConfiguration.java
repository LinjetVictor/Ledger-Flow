package com.ledgerflow.payment.application;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Supplies safe local defaults while allowing production integrations to
 * replace either port with a concrete provider or event transport bean.
 */
@Configuration(proxyBeanMethods = false)
class PaymentIntegrationConfiguration {

    @Bean
    @ConditionalOnMissingBean(EventPublisher.class)
    EventPublisher loggingEventPublisher() {
        return new LoggingEventPublisher();
    }

    @Bean
    @ConditionalOnMissingBean(ProviderStatusClient.class)
    ProviderStatusClient unconfiguredProviderStatusClient() {
        return new UnconfiguredProviderStatusClient();
    }
}
