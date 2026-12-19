package umastar.storage;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import umastar.config.CloudinaryProperties;

import java.util.regex.Pattern;

/**
 * Kiểm tra đường dẫn / URL ảnh có thực sự do API upload ảnh của hệ thống ({@code FileCategory.IMAGE}) sinh ra theo
 * cấu hình {@code STORAGE_PROVIDER} hiện hành hay không. Chặn URL ngoài, path traversal hoặc file thuộc nhóm khác.
 */
@Component
public class StoredImageUrlPolicy {

    private static final int MAX_URL_LENGTH = 500;
    private static final String CLOUDINARY_CDN_BASE = "https://res.cloudinary.com";
    private static final Pattern LOCAL_IMAGE_PATH = Pattern.compile(
            "^images/\\d{4}/(0[1-9]|1[0-2])/[0-9a-fA-F-]{36}\\.(jpg|jpeg|png)$");

    private final boolean cloudinaryMode;
    private final String cloudinaryImagePrefix;
    private final String cloudinaryFolderPrefix;

    @Autowired
    public StoredImageUrlPolicy(@Value("${app.storage.provider:local}") String provider,
                                CloudinaryProperties cloudinaryProperties) {
        this.cloudinaryMode = "cloudinary".equalsIgnoreCase(provider == null ? "" : provider.trim());
        String cloudName = cloudinaryProperties.getCloudName() == null ? "" : cloudinaryProperties.getCloudName().trim();
        String folder = trimSlashes(cloudinaryProperties.getFolder() == null || cloudinaryProperties.getFolder().isBlank()
                ? "umastar"
                : cloudinaryProperties.getFolder().trim());
        this.cloudinaryImagePrefix = cloudName.isEmpty() ? null : CLOUDINARY_CDN_BASE + "/" + cloudName + "/image/upload/";
        this.cloudinaryFolderPrefix = folder + "/" + FileCategory.IMAGE.getDirectory() + "/";
    }

    public boolean isValid(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank() || rawUrl.length() > MAX_URL_LENGTH) {
            return false;
        }
        if (containsUnsafeCharacters(rawUrl)) {
            return false;
        }
        if (cloudinaryMode) {
            return isValidCloudinaryImageUrl(rawUrl);
        }
        return LOCAL_IMAGE_PATH.matcher(rawUrl).matches();
    }

    private boolean isValidCloudinaryImageUrl(String url) {
        if (cloudinaryImagePrefix == null || !url.startsWith(cloudinaryImagePrefix)) {
            return false;
        }
        String remainder = url.substring(cloudinaryImagePrefix.length());
        if (remainder.startsWith("v") && remainder.indexOf('/') > 1) {
            String version = remainder.substring(1, remainder.indexOf('/'));
            if (version.chars().allMatch(Character::isDigit)) {
                remainder = remainder.substring(remainder.indexOf('/') + 1);
            }
        }
        if (!remainder.startsWith(cloudinaryFolderPrefix)) {
            return false;
        }
        String fileTail = remainder.substring(cloudinaryFolderPrefix.length() - FileCategory.IMAGE.getDirectory().length() - 1);
        return LOCAL_IMAGE_PATH.matcher(fileTail).matches();
    }

    private static boolean containsUnsafeCharacters(String value) {
        if (value.contains("..") || value.contains("\\") || value.contains("?") || value.contains("#")) {
            return true;
        }
        for (int i = 0; i < value.length(); i++) {
            if (Character.isWhitespace(value.charAt(i)) || Character.isISOControl(value.charAt(i))) {
                return true;
            }
        }
        return false;
    }

    private static String trimSlashes(String value) {
        int start = 0;
        int end = value.length();
        while (start < end && value.charAt(start) == '/') {
            start++;
        }
        while (end > start && value.charAt(end - 1) == '/') {
            end--;
        }
        return value.substring(start, end);
    }
}
