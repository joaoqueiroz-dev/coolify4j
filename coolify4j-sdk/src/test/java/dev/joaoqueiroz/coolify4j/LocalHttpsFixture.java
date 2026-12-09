package dev.joaoqueiroz.coolify4j;

import java.net.http.HttpClient;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.time.Duration;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;

import com.github.tomakehurst.wiremock.WireMockServer;

import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;

/**
 * Local HTTPS fixture with an ephemeral certificate and client-scoped trust.
 */
record LocalHttpsFixture(WireMockServer server, HttpClient httpClient) implements AutoCloseable {
    static LocalHttpsFixture start(Path tlsDirectory) throws Exception {
        Path keyStorePath = tlsDirectory.resolve("local-test.p12");
        String keytool = Path.of(System.getProperty("java.home"), "bin",
                System.getProperty("os.name").startsWith("Windows") ? "keytool.exe" : "keytool").toString();
        Process generateCertificate = new ProcessBuilder(keytool, "-genkeypair", "-alias", "local-test",
                "-keyalg", "RSA", "-keysize", "2048", "-validity", "2", "-dname", "CN=localhost",
                "-ext", "SAN=dns:localhost", "-storetype", "PKCS12", "-storepass", "password",
                "-keypass", "password", "-keystore", keyStorePath.toString())
                .redirectErrorStream(true).start();
        generateCertificate.getInputStream().readAllBytes();
        if (generateCertificate.waitFor() != 0) {
            throw new IllegalStateException("Could not generate the local test TLS certificate.");
        }
        WireMockServer server = new WireMockServer(wireMockConfig().dynamicHttpsPort().httpDisabled(true)
                .keystorePath(keyStorePath.toString()).keystoreType("PKCS12")
                .keystorePassword("password").keyManagerPassword("password"));
        server.start();
        // Trust only this locally generated certificate, in this client's context.
        KeyStore trustStore = KeyStore.getInstance("PKCS12");
        try (var input = Files.newInputStream(keyStorePath)) {
            trustStore.load(input, "password".toCharArray());
        }
        TrustManagerFactory trust = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        trust.init(trustStore);
        SSLContext tls = SSLContext.getInstance("TLS");
        tls.init(null, trust.getTrustManagers(), null);
        HttpClient httpClient = HttpClient.newBuilder().sslContext(tls)
                .connectTimeout(Duration.ofSeconds(3)).followRedirects(HttpClient.Redirect.NEVER).build();
        return new LocalHttpsFixture(server, httpClient);
    }

    @Override
    public void close() {
        server.stop();
    }
}
