package com.microsoft.migration.assets.worker.azureit;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AzureItContextTest {
    private Map<String, String> valid() {
        Map<String, String> values = new HashMap<>();
        values.put("AZURE_IT_APPROVED", "YES");
        values.put("AZURE_SUBSCRIPTION_ID", "test-subscription");
        values.put("AZURE_RESOURCE_GROUP", "test-group");
        values.put("AZURE_IT_PG_HOST", "test.postgres.database.azure.com");
        values.put("AZURE_IT_PG_DATABASE", "assets");
        values.put("AZURE_IT_PG_USER", "operator@example.com");
        values.put("AZURE_IT_BLOB_ENDPOINT", "https://teststorage.blob.core.windows.net");
        values.put("AZURE_IT_BLOB_CONTAINER", "assets");
        values.put("AZURE_IT_SERVICEBUS_NAMESPACE", "test-servicebus");
        values.put("AZURE_IT_SERVICEBUS_QUEUE", "test-queue");
        values.put("AZURE_IT_APP_SERVICEBUS_NAMESPACE", "test-servicebus.servicebus.windows.net");
        values.put("AZURE_IT_APP_SERVICEBUS_QUEUE", "app-queue");
        return values;
    }

    @Test
    void acceptsValidIsolatedTargets() {
        assertDoesNotThrow(() -> AzureItContext.validate(valid()));
    }

    @Test
    void rejectsUnapprovedMissingAndCiTargets() {
        var unapproved = valid();
        unapproved.remove("AZURE_IT_APPROVED");
        assertThrows(IllegalStateException.class, () -> AzureItContext.validate(unapproved));
        var missing = valid();
        missing.put("AZURE_IT_PG_HOST", "<host>");
        assertThrows(IllegalArgumentException.class, () -> AzureItContext.validate(missing));
        var ci = valid();
        ci.put("CI", "true");
        assertThrows(IllegalStateException.class, () -> AzureItContext.validate(ci));
    }

    @Test
    void rejectsAppQueueAndCredentialBearingEndpoint() {
        var sameQueue = valid();
        sameQueue.put("AZURE_IT_SERVICEBUS_QUEUE", "APP-QUEUE");
        assertThrows(IllegalArgumentException.class, () -> AzureItContext.validate(sameQueue));
        var endpoint = valid();
        endpoint.put("AZURE_IT_BLOB_ENDPOINT", "https://teststorage.blob.core.windows.net/?sig=secret");
        assertThrows(IllegalArgumentException.class, () -> AzureItContext.validate(endpoint));
    }
}
