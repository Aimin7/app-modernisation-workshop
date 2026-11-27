package com.microsoft.migration.assets.worker.azureit;

import com.azure.identity.AzureCliCredential;
import com.azure.identity.AzureCliCredentialBuilder;
import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.BlobContainerClientBuilder;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;

final class AzureItContext {
    static final String[] AZD_VALUES = {
        "AZURE_SUBSCRIPTION_ID", "AZURE_RESOURCE_GROUP", "AZURE_IT_PG_HOST", "AZURE_IT_PG_DATABASE",
        "AZURE_IT_BLOB_ENDPOINT", "AZURE_IT_BLOB_CONTAINER", "AZURE_IT_SERVICEBUS_NAMESPACE",
        "AZURE_IT_SERVICEBUS_QUEUE", "AZURE_IT_APP_SERVICEBUS_NAMESPACE", "AZURE_IT_APP_SERVICEBUS_QUEUE"
    };
    final Map<String, String> values;
    final AzureCliCredential credential;

    AzureItContext() throws IOException, InterruptedException {
        values = System.getenv();
        validate(values);
        if (!"user".equals(command("az", "account", "show", "--query", "user.type", "--output", "tsv"))
                || !get("AZURE_IT_PG_USER").equals(command("az", "account", "show", "--query", "user.name", "--output", "tsv"))
                || !get("AZURE_SUBSCRIPTION_ID").equalsIgnoreCase(command("az", "account", "show", "--query", "id", "--output", "tsv"))) {
            throw new IllegalStateException("Azure CLI user or subscription does not match the approved target");
        }
        for (String name : AZD_VALUES) {
            if (!get(name).equals(command("azd", "env", "get-value", name))) {
                throw new IllegalStateException("azd target changed or is unavailable: " + name);
            }
        }
        credential = new AzureCliCredentialBuilder().build();
    }

    static void validate(Map<String, String> env) {
        if (!"YES".equals(env.get("AZURE_IT_APPROVED")) || env.containsKey("CI")) {
            throw new IllegalStateException("Azure integration tests require the interactive runner and are forbidden in CI");
        }
        for (String name : AZD_VALUES) {
            required(env, name);
        }
        required(env, "AZURE_IT_PG_USER");
        if (!env.get("AZURE_IT_PG_HOST").matches("(?i)[a-z0-9][a-z0-9-]*\\.postgres\\.database\\.azure\\.com")
                || !env.get("AZURE_IT_PG_DATABASE").matches("[A-Za-z0-9_-]+")) {
            throw new IllegalArgumentException("Invalid PostgreSQL target");
        }
        URI endpoint = URI.create(env.get("AZURE_IT_BLOB_ENDPOINT"));
        if (!"https".equals(endpoint.getScheme()) || endpoint.getHost() == null
                || !endpoint.getHost().matches("[a-z0-9]{3,24}\\.blob\\.core\\.windows\\.net")
                || endpoint.getUserInfo() != null || endpoint.getPort() != -1
                || endpoint.getQuery() != null || endpoint.getFragment() != null
                || !(endpoint.getPath().isEmpty() || "/".equals(endpoint.getPath()))) {
            throw new IllegalArgumentException("Invalid Blob endpoint");
        }
        if (!env.get("AZURE_IT_BLOB_CONTAINER").matches("[a-z0-9][a-z0-9-]{1,61}[a-z0-9]")
                || !env.get("AZURE_IT_SERVICEBUS_QUEUE").matches("[A-Za-z0-9][A-Za-z0-9._-]{0,259}")
                || !env.get("AZURE_IT_APP_SERVICEBUS_QUEUE").matches("[A-Za-z0-9][A-Za-z0-9._-]{0,259}")) {
            throw new IllegalArgumentException("Invalid Blob container or Service Bus queue");
        }
        if (namespace(env.get("AZURE_IT_SERVICEBUS_NAMESPACE")).equals(namespace(env.get("AZURE_IT_APP_SERVICEBUS_NAMESPACE")))
                && env.get("AZURE_IT_SERVICEBUS_QUEUE").equalsIgnoreCase(env.get("AZURE_IT_APP_SERVICEBUS_QUEUE"))) {
            throw new IllegalArgumentException("Test queue must differ from the application queue");
        }
    }

    private static void required(Map<String, String> env, String name) {
        String value = env.get(name);
        if (value == null || value.isBlank() || !value.equals(value.trim())
                || value.matches("<.*>") || value.contains("\n") || value.contains("\r")) {
            throw new IllegalArgumentException("Missing or invalid target: " + name);
        }
    }

    static String namespace(String value) {
        String name = value.toLowerCase(Locale.ROOT);
        if (!name.endsWith(".servicebus.windows.net")) {
            name += ".servicebus.windows.net";
        }
        if (!name.matches("[a-z0-9][a-z0-9-]{4,48}[a-z0-9]\\.servicebus\\.windows\\.net")) {
            throw new IllegalArgumentException("Invalid Service Bus namespace");
        }
        return name;
    }

    String get(String name) {
        return values.get(name);
    }

    BlobContainerClient container() {
        return new BlobContainerClientBuilder().endpoint(get("AZURE_IT_BLOB_ENDPOINT"))
                .containerName(get("AZURE_IT_BLOB_CONTAINER")).credential(credential).buildClient();
    }

    private static String command(String... args) throws IOException, InterruptedException {
        String[] executable = args;
        if (System.getProperty("os.name").toLowerCase(Locale.ROOT).contains("windows")) {
            executable = new String[args.length + 3];
            executable[0] = "cmd.exe";
            executable[1] = "/d";
            executable[2] = "/c";
            System.arraycopy(args, 0, executable, 3, args.length);
        }
        Process process = new ProcessBuilder(executable).redirectError(ProcessBuilder.Redirect.DISCARD).start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
        if (process.waitFor() != 0 || output.isBlank() || output.contains("\n") || output.contains("\r")) {
            throw new IllegalStateException("Could not verify Azure CLI or azd context");
        }
        return output;
    }
}
