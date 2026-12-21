package umastar.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import umastar.entity.User;
import umastar.enums.Role;
import umastar.enums.UserStatus;
import umastar.exception.ErrorCode;
import umastar.repository.UserRepository;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class FileControllerIntegrationTest {

    @TempDir
    static Path tempUploadDir;

    @DynamicPropertySource
    static void useIsolatedLocalStorage(DynamicPropertyRegistry registry) {
        registry.add("app.storage.provider", () -> "local");
        registry.add("app.upload.dir", () -> tempUploadDir.toString());
    }

    private static final Pattern ACCESS_TOKEN_PATTERN = Pattern.compile("\"accessToken\":\"([^\"]+)\"");
    private static final Pattern URL_PATTERN = Pattern.compile("\"url\":\"([^\"]+)\"");
    private static final byte[] VALID_PNG = new byte[]{
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00
    };

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
    }

    @Test
    void uploadFileRequiresAuthValidatesTypeAndReturnsMetadata() throws Exception {
        MockMultipartFile png = new MockMultipartFile("file", "horse.png", "image/png", VALID_PNG);

        mockMvc.perform(multipart("/api/v1/files/upload").file(png))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(ErrorCode.UNAUTHORIZED.getCode()));

        String token = loginAs("uploader@umastar.local", Role.CUSTOMER);

        String pngJson = mockMvc.perform(multipart("/api/v1/files/upload")
                        .file(png)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.url", startsWith("images/")))
                .andExpect(jsonPath("$.originalName").value("horse.png"))
                .andExpect(jsonPath("$.contentType").value("image/png"))
                .andExpect(jsonPath("$.category").value("IMAGE"))
                .andReturn().getResponse().getContentAsString();
        String pngPath = extractUrl(pngJson);

        // Xem / tai lai file local can dang nhap va tra dung content-type + bytes
        mockMvc.perform(get("/api/v1/files/" + pngPath))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(ErrorCode.UNAUTHORIZED.getCode()));

        mockMvc.perform(get("/api/v1/files/" + pngPath)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("inline")))
                .andExpect(content().bytes(VALID_PNG));

        // Chan sai duoi theo category hoac ten file khong hop le / khong ton tai
        mockMvc.perform(get("/api/v1/files/images/2026/12/11111111-1111-4111-8111-111111111111.pdf")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.INVALID_FILE_NAME.getCode()));

        mockMvc.perform(get("/api/v1/files/images/2026/12/11111111-1111-4111-8111-111111111111.png")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(ErrorCode.FILE_NOT_FOUND.getCode()));

        byte[] pdfBytes = "%PDF-1.4\nok".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile pdf = new MockMultipartFile(
                "file", "health.pdf", "application/pdf", pdfBytes);
        String pdfJson = mockMvc.perform(multipart("/api/v1/files/upload")
                        .file(pdf)
                        .param("category", "DOCUMENT")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.url", startsWith("documents/")))
                .andExpect(jsonPath("$.category").value("DOCUMENT"))
                .andReturn().getResponse().getContentAsString();
        String pdfPath = extractUrl(pdfJson);

        mockMvc.perform(get("/api/v1/files/" + pdfPath)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(content().bytes(pdfBytes));

        MockMultipartFile spoofed = new MockMultipartFile(
                "file", "evil.jpg", "image/jpeg", "not-jpg".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/v1/files/upload")
                        .file(spoofed)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.code").value(ErrorCode.UNSUPPORTED_FILE_TYPE.getCode()));
    }

    private String loginAs(String email, Role role) throws Exception {
        User u = new User();
        u.setFullName("File Tester");
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode("Password1"));
        u.setRole(role);
        u.setStatus(UserStatus.ACTIVE);
        u.setEmailVerified(true);
        userRepository.saveAndFlush(u);

        String json = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "%s", "password": "Password1" }
                                """.formatted(email)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        Matcher matcher = ACCESS_TOKEN_PATTERN.matcher(json);
        assertTrue(matcher.find());
        return matcher.group(1);
    }

    private String extractUrl(String json) {
        Matcher matcher = URL_PATTERN.matcher(json);
        assertTrue(matcher.find());
        return matcher.group(1);
    }
}

