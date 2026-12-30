package org.magasbook.integration;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPairGenerator;
import java.time.Duration;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.Network;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.images.builder.Transferable;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.lifecycle.Startables;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.MountableFile;

final class MarketStack implements BeforeAllCallback, AutoCloseable {
    private static final Map<String, Integer> SERVICES = Map.of(
            "user", 8081, "order", 8082, "product", 8083, "auth", 8084, "review", 8085, "notification", 8086);

    private final Network network = Network.newNetwork();
    private final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17")
            .withNetwork(network).withNetworkAliases("postgres");
    private final KafkaContainer kafka = new KafkaContainer("apache/kafka:4.1.2")
            .withNetwork(network).withListener("kafka:19092")
            .withEnv("KAFKA_HEAP_OPTS", "-Xms128m -Xmx384m")
            .withEnv("KAFKA_GROUP_INITIAL_REBALANCE_DELAY_MS", "0");
    private final GenericContainer<?> mail = new GenericContainer<>("axllent/mailpit:v1.26.0")
            .withNetwork(network).withNetworkAliases("mail").withExposedPorts(8025);
    private final Map<String, GenericContainer<?>> applications = new LinkedHashMap<>();
    private final String secret = UUID.randomUUID().toString();

    @Override
    public void beforeAll(ExtensionContext context) throws Exception {
        // The root store closes the shared stack after the last IT class, including on failure.
        var store = context.getRoot().getStore(ExtensionContext.Namespace.create(MarketStack.class));
        if (store.get("stack") != null) {
            return;
        }
        store.put("stack", this);
        Startables.deepStart(postgres, kafka, mail).join();

        var gateway = application("api-gateway", 8080);
        for (var entry : SERVICES.entrySet()) {
            String name = entry.getKey();
            String module = name + "-service";
            String database = name + "_db";
            database(postgres.getDatabaseName()).execute("CREATE DATABASE " + database);
            application(module, entry.getValue())
                    .withEnv("DB_URL", "jdbc:postgresql://postgres:5432/" + database)
                    .withEnv("DB_USER", postgres.getUsername())
                    .withEnv("DB_PASSWORD", postgres.getPassword())
                    .withEnv("SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE", "5")
                    .withEnv("KAFKA_BOOTSTRAP_SERVERS", "kafka:19092");
            gateway.withEnv("SERVICES_" + name.toUpperCase(Locale.ROOT), "http://" + module + ":" + entry.getValue());
        }

        applications.get("order-service").withEnv("ORDER_EXPIRATION_POLL_DELAY", "250ms");
        var generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        var keys = generator.generateKeyPair();
        applications.get("auth-service")
                .withCopyToContainer(pem("PRIVATE", keys.getPrivate().getEncoded()), "/keys/private.pem")
                .withCopyToContainer(pem("PUBLIC", keys.getPublic().getEncoded()), "/keys/public.pem")
                .withEnv("JWT_PRIVATE_KEY_LOCATION", "file:/keys/private.pem")
                .withEnv("JWT_PUBLIC_KEY_LOCATION", "file:/keys/public.pem");
        configureMail(applications.get("auth-service"));
        configureMail(applications.get("notification-service"));
        Startables.deepStart(applications.values()).join();
    }

    private GenericContainer<?> application(String module, int port) {
        String jar = module + "-" + System.getProperty("project.version") + ".jar";
        Path path = Path.of("..", module, "target", jar).toAbsolutePath().normalize();
        if (!Files.isRegularFile(path)) {
            throw new IllegalStateException("Missing " + path + ". Run mvn -Pintegration-tests clean verify from the root");
        }
        var app = new GenericContainer<>("eclipse-temurin:21-jre")
                .withNetwork(network).withNetworkAliases(module).withExposedPorts(port)
                .withCopyFileToContainer(MountableFile.forHostPath(path), "/app.jar")
                .withCommand("java", "-XX:ActiveProcessorCount=2", "-XX:+UseSerialGC", "-Xmx192m", "-jar", "/app.jar")
                .withEnv("AUTH_INTROSPECTION_SECRET", secret)
                .withEnv("AUTH_INTROSPECTION_URI", "http://auth-service:8084/internal/tokens/introspect")
                .withEnv("SERVICES_PRODUCT", "http://product-service:8083")
                .waitingFor(Wait.forHttp("/actuator/health/readiness").forStatusCode(200))
                .withStartupTimeout(Duration.ofMinutes(3));
        applications.put(module, app);
        return app;
    }

    private static Transferable pem(String type, byte[] key) {
        return Transferable.of("-----BEGIN " + type + " KEY-----\n"
                + Base64.getMimeEncoder().encodeToString(key) + "\n-----END " + type + " KEY-----\n", 0600);
    }

    private static void configureMail(GenericContainer<?> service) {
        service.withEnv("EMAIL_ENABLED", "true")
                .withEnv("SMTP_HOST", "mail").withEnv("SMTP_PORT", "1025")
                .withEnv("SMTP_FROM", "shop@example.test")
                .withEnv("SMTP_AUTH", "false").withEnv("SMTP_STARTTLS", "false");
    }

    String url(String module) {
        var container = applications.get(module);
        return "http://" + container.getHost() + ":" + container.getFirstMappedPort();
    }

    String mailUrl() {
        return "http://" + mail.getHost() + ":" + mail.getFirstMappedPort();
    }

    String bootstrapServers() {
        return kafka.getBootstrapServers();
    }

    JdbcTemplate database(String name) {
        var url = "jdbc:postgresql://" + postgres.getHost() + ":" + postgres.getFirstMappedPort() + "/" + name;
        return new JdbcTemplate(new DriverManagerDataSource(url, postgres.getUsername(), postgres.getPassword()));
    }

    @Override
    public void close() {
        applications.values().parallelStream().forEach(GenericContainer::close);
        mail.close();
        kafka.close();
        postgres.close();
        network.close();
    }
}
