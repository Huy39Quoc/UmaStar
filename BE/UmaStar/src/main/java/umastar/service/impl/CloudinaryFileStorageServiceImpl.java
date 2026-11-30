package umastar.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import umastar.config.CloudinaryProperties;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;
import umastar.service.FileStorageService;
import umastar.storage.AllowedFileType;
import umastar.storage.FileCategory;
import umastar.storage.FileValidator;
import umastar.storage.StoredFile;
import umastar.storage.ValidatedFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Duration;
import java.time.YearMonth;
import java.util.HexFormat;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Triển khai {@link FileStorageService} lưu ảnh & tệp lên Cloudinary (kích hoạt khi {@code app.storage.provider=cloudinary}).
 * Dùng Cloudinary Signed Upload REST API với chữ ký SHA-1 từ {@code CLOUDINARY_CLOUD_NAME}, {@code CLOUDINARY_API_KEY},
 * {@code CLOUDINARY_API_SECRET}; trả về {@code secure_url} để lưu trực tiếp vào DB.
 */
@Service
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "cloudinary")
public class CloudinaryFileStorageServiceImpl implements FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(CloudinaryFileStorageServiceImpl.class);
    private static final String DEFAULT_API_BASE_URL = "https://api.cloudinary.com/v1_1";
    private static final String DEFAULT_CDN_BASE_URL = "https://res.cloudinary.com";
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(30);

    private final String cloudName;
    private final String apiKey;
    private final String apiSecret;
    private final String baseFolder;
    private final String apiBaseUrl;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final Clock clock;

    @Autowired
    public CloudinaryFileStorageServiceImpl(CloudinaryProperties properties, ObjectMapper objectMapper) {
        this(properties,
                objectMapper,
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build(),
                Clock.systemUTC(),
                DEFAULT_API_BASE_URL);
    }

    CloudinaryFileStorageServiceImpl(CloudinaryProperties properties,
                                 ObjectMapper objectMapper,
                                 HttpClient httpClient,
                                 Clock clock,
                                 String apiBaseUrl) {
        this.cloudName = requireConfigured(properties.getCloudName(), "CLOUDINARY_CLOUD_NAME");
        this.apiKey = requireConfigured(properties.getApiKey(), "CLOUDINARY_API_KEY");
        this.apiSecret = requireConfigured(properties.getApiSecret(), "CLOUDINARY_API_SECRET");
        String folder = properties.getFolder();
        this.baseFolder = (folder == null || folder.isBlank()) ? "umastar" : trimSlashes(folder.trim());
        this.apiBaseUrl = trimTrailingSlash(Objects.requireNonNull(apiBaseUrl));
        this.objectMapper = Objects.requireNonNull(objectMapper);
        this.httpClient = Objects.requireNonNull(httpClient);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public StoredFile store(MultipartFile file, FileCategory category) {
        ValidatedFile validated = FileValidator.validate(file, category);
        byte[] bytes = readBytes(file, category);

        YearMonth now = YearMonth.now(clock);
        String folder = String.format("%s/%s/%d/%02d",
                baseFolder, category.getDirectory(), now.getYear(), now.getMonthValue());
        String publicId = UUID.randomUUID().toString();
        String timestamp = String.valueOf(clock.instant().getEpochSecond());

        TreeMap<String, String> signedParams = new TreeMap<>();
        signedParams.put("folder", folder);
        signedParams.put("public_id", publicId);
        signedParams.put("timestamp", timestamp);
        String signature = sign(signedParams);

        String resourceType = validated.type() == AllowedFileType.PDF ? "raw" : "image";
        String endpoint = String.format("%s/%s/%s/upload", apiBaseUrl, cloudName, resourceType);
        String boundary = "----UmaStarBoundary" + UUID.randomUUID().toString().replace("-", "");

        byte[] multipartBody = buildUploadBody(
                boundary, signedParams, signature, validated.originalName(), validated.type().getMimeType(), bytes);

        HttpRequest request = HttpRequest.newBuilder(URI.create(endpoint))
                .timeout(REQUEST_TIMEOUT)
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(HttpRequest.BodyPublishers.ofByteArray(multipartBody))
                .build();

        String secureUrl = executeUpload(request);
        return new StoredFile(secureUrl, validated.originalName(), validated.type().getMimeType(), bytes.length);
    }

    @Override
    public Resource load(String path) {
        URI uri = validateAllowedCdnUrl(path);
        try {
            return new UrlResource(uri);
        } catch (MalformedURLException e) {
            throw new AppException(ErrorCode.INVALID_FILE_NAME);
        }
    }

    @Override
    public void delete(String path) {
        CloudinaryTarget target = parseTargetFromUrl(path);
        String timestamp = String.valueOf(clock.instant().getEpochSecond());

        TreeMap<String, String> signedParams = new TreeMap<>();
        signedParams.put("public_id", target.publicId());
        signedParams.put("timestamp", timestamp);
        String signature = sign(signedParams);

        String form = String.format("public_id=%s&timestamp=%s&api_key=%s&signature=%s",
                urlEncode(target.publicId()),
                urlEncode(timestamp),
                urlEncode(apiKey),
                urlEncode(signature));

        String endpoint = String.format("%s/%s/%s/destroy", apiBaseUrl, cloudName, target.resourceType());
        HttpRequest request = HttpRequest.newBuilder(URI.create(endpoint))
                .timeout(REQUEST_TIMEOUT)
                .header("Content-Type", MediaType.APPLICATION_FORM_URLENCODED_VALUE)
                .POST(HttpRequest.BodyPublishers.ofString(form))
                .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 400) {
                log.error("Cloudinary destroy that bai status={}: {}", response.statusCode(), response.body());
                throw new AppException(ErrorCode.FILE_STORAGE_ERROR);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Bi ngat khi xoa file tren Cloudinary", e);
            throw new AppException(ErrorCode.FILE_STORAGE_ERROR);
        } catch (IOException e) {
            log.error("Loi ket noi khi xoa file tren Cloudinary", e);
            throw new AppException(ErrorCode.FILE_STORAGE_ERROR);
        }
    }

    // ===================== Ham noi bo =====================

    private String executeUpload(HttpRequest request) {
        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                log.error("Cloudinary upload that bai status={}: {}", response.statusCode(), response.body());
                throw new AppException(ErrorCode.FILE_STORAGE_ERROR);
            }
            JsonNode root = objectMapper.readTree(response.body());
            JsonNode secureUrlNode = root.get("secure_url");
            if (secureUrlNode == null || secureUrlNode.isNull()) {
                log.error("Phan hoi Cloudinary khong co secure_url");
                throw new AppException(ErrorCode.FILE_STORAGE_ERROR);
            }
            String secureUrl = secureUrlNode.asString("");
            if (secureUrl.isBlank()) {
                log.error("Phan hoi Cloudinary co secure_url rong");
                throw new AppException(ErrorCode.FILE_STORAGE_ERROR);
            }
            return secureUrl;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Bi ngat khi upload file len Cloudinary", e);
            throw new AppException(ErrorCode.FILE_STORAGE_ERROR);
        } catch (IOException e) {
            log.error("Loi ket noi khi upload file len Cloudinary", e);
            throw new AppException(ErrorCode.FILE_STORAGE_ERROR);
        }
    }

    private byte[] readBytes(MultipartFile file, FileCategory category) {
        try {
            byte[] bytes = file.getBytes();
            if (bytes.length > category.getMaxBytes()) {
                throw FileValidator.tooLarge(category);
            }
            return bytes;
        } catch (IOException e) {
            log.error("Khong the doc du lieu file tai len", e);
            throw new AppException(ErrorCode.FILE_STORAGE_ERROR);
        }
    }

    private byte[] buildUploadBody(String boundary, Map<String, String> signedParams, String signature,
                                   String originalName, String mimeType, byte[] fileBytes) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            for (Map.Entry<String, String> entry : signedParams.entrySet()) {
                writeFormField(out, boundary, entry.getKey(), entry.getValue());
            }
            writeFormField(out, boundary, "api_key", apiKey);
            writeFormField(out, boundary, "signature", signature);

            String safeFileName = originalName.replace("\"", "_");
            String fileHeader = "--" + boundary + "\r\n"
                    + "Content-Disposition: form-data; name=\"file\"; filename=\"" + safeFileName + "\"\r\n"
                    + "Content-Type: " + mimeType + "\r\n\r\n";
            out.write(fileHeader.getBytes(StandardCharsets.UTF_8));
            out.write(fileBytes);
            out.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
            return out.toByteArray();
        } catch (IOException e) {
            throw new AppException(ErrorCode.FILE_STORAGE_ERROR);
        }
    }

    private static void writeFormField(ByteArrayOutputStream out, String boundary, String name, String value)
            throws IOException {
        String part = "--" + boundary + "\r\n"
                + "Content-Disposition: form-data; name=\"" + name + "\"\r\n\r\n"
                + value + "\r\n";
        out.write(part.getBytes(StandardCharsets.UTF_8));
    }

    String sign(TreeMap<String, String> sortedParams) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> entry : sortedParams.entrySet()) {
            if (sb.length() > 0) {
                sb.append('&');
            }
            sb.append(entry.getKey()).append('=').append(entry.getValue());
        }
        sb.append(apiSecret);
        try {
            byte[] digest = MessageDigest.getInstance("SHA-1").digest(sb.toString().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-1 khong kha dung", e);
        }
    }

    private URI validateAllowedCdnUrl(String path) {
        if (path == null || path.isBlank()) {
            throw new AppException(ErrorCode.INVALID_FILE_NAME);
        }
        String allowedPrefix = DEFAULT_CDN_BASE_URL + "/" + cloudName + "/";
        if (!path.startsWith(allowedPrefix)) {
            throw new AppException(ErrorCode.INVALID_FILE_NAME);
        }
        try {
            return URI.create(path);
        } catch (IllegalArgumentException e) {
            throw new AppException(ErrorCode.INVALID_FILE_NAME);
        }
    }

    private CloudinaryTarget parseTargetFromUrl(String path) {
        URI uri = validateAllowedCdnUrl(path);
        String rawPath = uri.getPath();
        String expectedPrefix = "/" + cloudName + "/";
        String remainder = rawPath.substring(expectedPrefix.length());
        String resourceType;
        String afterUpload;
        if (remainder.startsWith("image/upload/")) {
            resourceType = "image";
            afterUpload = remainder.substring("image/upload/".length());
        } else if (remainder.startsWith("raw/upload/")) {
            resourceType = "raw";
            afterUpload = remainder.substring("raw/upload/".length());
        } else {
            throw new AppException(ErrorCode.INVALID_FILE_NAME);
        }

        if (afterUpload.startsWith("v") && afterUpload.indexOf('/') > 1) {
            String maybeVersion = afterUpload.substring(1, afterUpload.indexOf('/'));
            if (maybeVersion.chars().allMatch(Character::isDigit)) {
                afterUpload = afterUpload.substring(afterUpload.indexOf('/') + 1);
            }
        }
        if (afterUpload.isBlank()) {
            throw new AppException(ErrorCode.INVALID_FILE_NAME);
        }
        if ("image".equals(resourceType)) {
            int lastSlash = afterUpload.lastIndexOf('/');
            int lastDot = afterUpload.lastIndexOf('.');
            if (lastDot > lastSlash) {
                afterUpload = afterUpload.substring(0, lastDot);
            }
        }
        return new CloudinaryTarget(resourceType, afterUpload);
    }

    private static String requireConfigured(String value, String envKey) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Thieu cau hinh " + envKey + " khi STORAGE_PROVIDER=cloudinary");
        }
        return value.trim();
    }

    private static String trimSlashes(String value) {
        int start = 0;
        int end = value.length();
        while (start < end && value.charAt(start) == '/') start++;
        while (end > start && value.charAt(end - 1) == '/') end--;
        return value.substring(start, end);
    }

    private static String trimTrailingSlash(String value) {
        int end = value.length();
        while (end > 0 && value.charAt(end - 1) == '/') end--;
        return value.substring(0, end);
    }

    private static String urlEncode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private record CloudinaryTarget(String resourceType, String publicId) {
    }
}

