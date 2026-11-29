package umastar.service.impl;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import tools.jackson.databind.ObjectMapper;
import umastar.config.CloudinaryProperties;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;
import umastar.storage.FileCategory;
import umastar.storage.StoredFile;

import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class CloudinaryFileStorageServiceImplTest {

    private static final byte[] VALID_PNG = new byte[]{
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00
    };

    private static CloudinaryProperties props() {
        CloudinaryProperties p = new CloudinaryProperties();
        p.setCloudName("demo-cloud");
        p.setApiKey("demo-key");
        p.setApiSecret("demo-secret");
        p.setFolder("umastar");
        return p;
    }

    @Test
    void storeImageUploadsWithSha1SignatureAndReturnsSecureUrl() throws Exception {
        AtomicReference<String> requestPath = new AtomicReference<>();
        AtomicReference<String> requestBody = new AtomicReference<>();
        HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/demo-cloud/image/upload", exchange -> {
            requestPath.set(exchange.getRequestURI().getPath());
            requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] resp = """
                    {"secure_url":"https://res.cloudinary.com/demo-cloud/image/upload/v1700000000/umastar/images/2026/11/horse.png"}
                    """.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, resp.length);
            exchange.getResponseBody().write(resp);
            exchange.close();
        });
        server.start();
        try {
            Clock fixedClock = Clock.fixed(Instant.parse("2026-11-29T10:00:00Z"), ZoneOffset.UTC);
            String baseUrl = "http://localhost:" + server.getAddress().getPort();
            CloudinaryFileStorageServiceImpl service = new CloudinaryFileStorageServiceImpl(
                    props(), new ObjectMapper(), HttpClient.newHttpClient(), fixedClock, baseUrl);

            MockMultipartFile file = new MockMultipartFile("file", "horse.png", "image/png", VALID_PNG);
            StoredFile stored = service.store(file, FileCategory.IMAGE);

            assertEquals("/demo-cloud/image/upload", requestPath.get());
            assertEquals("https://res.cloudinary.com/demo-cloud/image/upload/v1700000000/umastar/images/2026/11/horse.png",
                    stored.path());
            assertEquals("image/png", stored.contentType());
            assertTrue(requestBody.get().contains("umastar/images/2026/11"));
            assertTrue(requestBody.get().contains("demo-key"));
            assertTrue(requestBody.get().contains(String.valueOf(fixedClock.instant().getEpochSecond())));
        } finally {
            server.stop(0);
        }
    }

    @Test
    void storePdfUsesRawEndpointAndSignatureMatchesSpec() throws Exception {
        AtomicReference<String> rawPath = new AtomicReference<>();
        HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/demo-cloud/raw/upload", exchange -> {
            rawPath.set(exchange.getRequestURI().getPath());
            exchange.getRequestBody().readAllBytes();
            byte[] resp = """
                    {"secure_url":"https://res.cloudinary.com/demo-cloud/raw/upload/v1700000000/umastar/documents/2026/11/doc.pdf"}
                    """.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, resp.length);
            exchange.getResponseBody().write(resp);
            exchange.close();
        });
        server.start();
        try {
            Clock fixedClock = Clock.fixed(Instant.parse("2026-11-29T10:00:00Z"), ZoneOffset.UTC);
            String baseUrl = "http://localhost:" + server.getAddress().getPort();
            CloudinaryFileStorageServiceImpl service = new CloudinaryFileStorageServiceImpl(
                    props(), new ObjectMapper(), HttpClient.newHttpClient(), fixedClock, baseUrl);

            MockMultipartFile pdf = new MockMultipartFile("file", "cert.pdf", "application/pdf", "%PDF-1.4\nok".getBytes());
            StoredFile stored = service.store(pdf, FileCategory.DOCUMENT);

            assertEquals("/demo-cloud/raw/upload", rawPath.get());
            assertEquals("application/pdf", stored.contentType());

            TreeMap<String, String> params = new TreeMap<>();
            params.put("public_id", "sample");
            params.put("timestamp", "1700000000");
            assertEquals(40, service.sign(params).length());
        } finally {
            server.stop(0);
        }
    }

    @Test
    void loadRejectsUntrustedHostAndDeleteSendsSignedDestroyRequest() throws Exception {
        AtomicReference<String> destroyBody = new AtomicReference<>();
        HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/demo-cloud/image/destroy", exchange -> {
            destroyBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] resp = "{\"result\":\"ok\"}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, resp.length);
            exchange.getResponseBody().write(resp);
            exchange.close();
        });
        server.start();
        try {
            Clock fixedClock = Clock.fixed(Instant.parse("2026-11-29T10:00:00Z"), ZoneOffset.UTC);
            String baseUrl = "http://localhost:" + server.getAddress().getPort();
            CloudinaryFileStorageServiceImpl service = new CloudinaryFileStorageServiceImpl(
                    props(), new ObjectMapper(), HttpClient.newHttpClient(), fixedClock, baseUrl);

            AppException ssrf = assertThrows(AppException.class, () -> service.load("https://evil.example/a.png"));
            assertEquals(ErrorCode.INVALID_FILE_NAME, ssrf.getErrorCode());

            assertNotNull(service.load("https://res.cloudinary.com/demo-cloud/image/upload/v1/umastar/images/a.png"));

            service.delete("https://res.cloudinary.com/demo-cloud/image/upload/v1700/umastar/images/2026/11/abc.jpg");
            assertTrue(destroyBody.get().contains("public_id=umastar%2Fimages%2F2026%2F11%2Fabc"));
            assertTrue(destroyBody.get().contains("signature="));
        } finally {
            server.stop(0);
        }
    }

    @Test
    void rejectsMissingCredentialsAndInvalidFile() {
        CloudinaryProperties missing = new CloudinaryProperties();
        missing.setCloudName("c");
        missing.setApiKey("k");
        assertThrows(IllegalStateException.class, () -> new CloudinaryFileStorageServiceImpl(missing, new ObjectMapper()));

        CloudinaryFileStorageServiceImpl service = new CloudinaryFileStorageServiceImpl(
                props(), new ObjectMapper(), HttpClient.newHttpClient(), Clock.systemUTC(), "http://localhost:1");
        MockMultipartFile fakeJpg = new MockMultipartFile("file", "bad.jpg", "image/jpeg", "evil".getBytes());
        AppException ex = assertThrows(AppException.class, () -> service.store(fakeJpg, FileCategory.IMAGE));
        assertEquals(ErrorCode.UNSUPPORTED_FILE_TYPE, ex.getErrorCode());
    }
}

