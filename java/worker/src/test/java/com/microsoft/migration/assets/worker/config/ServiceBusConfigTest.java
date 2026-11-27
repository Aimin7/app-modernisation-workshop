package com.microsoft.migration.assets.worker.config;

import org.junit.jupiter.api.Test;
import com.azure.messaging.servicebus.ServiceBusProcessorClient;
import com.azure.spring.messaging.servicebus.core.ServiceBusProcessorFactory;
import com.azure.spring.messaging.servicebus.core.listener.ServiceBusMessageListenerContainer;
import com.azure.spring.messaging.servicebus.core.properties.ServiceBusContainerProperties;
import org.springframework.context.support.GenericApplicationContext;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.*;

class ServiceBusConfigTest {
    @Test
    void listenerRequiresExplicitSettlement() {
        assertFalse(new ServiceBusConfig().processorPropertiesSupplier().getProperties(null).getAutoComplete());
    }

    @Test
    void springShutdownStopsTheServiceBusProcessor() {
        ServiceBusProcessorFactory factory = mock(ServiceBusProcessorFactory.class);
        ServiceBusProcessorClient processor = mock(ServiceBusProcessorClient.class);
        when(factory.createProcessor(eq("image-processing"), any(ServiceBusContainerProperties.class)))
                .thenReturn(processor);
        ServiceBusContainerProperties properties = new ServiceBusContainerProperties();
        properties.setEntityName("image-processing");
        try (GenericApplicationContext context = new GenericApplicationContext()) {
            context.registerBean(ServiceBusMessageListenerContainer.class,
                    () -> new ServiceBusMessageListenerContainer(factory, properties));
            context.refresh();
            verify(processor).start();
        }
        verify(processor).stop();
    }
}
