package umastar.storage;

import org.junit.jupiter.api.Test;
import umastar.config.CloudinaryProperties;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StoredImageUrlPolicyTest {

    @Test
    void validatesLocalImagePathsStrictly() {
        CloudinaryProperties props = new CloudinaryProperties();
        StoredImageUrlPolicy policy = new StoredImageUrlPolicy("local", props);

        String valid = "images/2026/12/" + UUID.randomUUID() + ".jpg";
        assertTrue(policy.isValid(valid));
        assertTrue(policy.isValid("images/2026/05/" + UUID.randomUUID() + ".png"));

        assertFalse(policy.isValid(null));
        assertFalse(policy.isValid("   "));
        assertFalse(policy.isValid("documents/2026/12/" + UUID.randomUUID() + ".pdf"));
        assertFalse(policy.isValid("signatures/2026/12/" + UUID.randomUUID() + ".png"));
        assertFalse(policy.isValid("../" + valid));
        assertFalse(policy.isValid("/" + valid));
        assertFalse(policy.isValid("https://res.cloudinary.com/demo/image/upload/umastar/" + valid));
    }

    @Test
    void validatesCloudinaryImageUrlsStrictly() {
        CloudinaryProperties props = new CloudinaryProperties();
        props.setCloudName("dyivj7kw");
        props.setFolder("umastar");
        StoredImageUrlPolicy policy = new StoredImageUrlPolicy("cloudinary", props);

        String id = UUID.randomUUID().toString();
        assertTrue(policy.isValid("https://res.cloudinary.com/dyivj7kw/image/upload/v1765000000/umastar/images/2026/12/" + id + ".jpg"));
        assertTrue(policy.isValid("https://res.cloudinary.com/dyivj7kw/image/upload/umastar/images/2026/12/" + id + ".png"));

        assertFalse(policy.isValid("https://res.cloudinary.com/other/image/upload/umastar/images/2026/12/" + id + ".jpg"));
        assertFalse(policy.isValid("https://res.cloudinary.com/dyivj7kw/raw/upload/umastar/images/2026/12/" + id + ".jpg"));
        assertFalse(policy.isValid("https://res.cloudinary.com/dyivj7kw/image/upload/otherfolder/images/2026/12/" + id + ".jpg"));
        assertFalse(policy.isValid("https://res.cloudinary.com/dyivj7kw/image/upload/umastar/images/2026/12/" + id + ".jpg?foo=bar"));
        assertFalse(policy.isValid("images/2026/12/" + id + ".jpg"));
    }
}

