package com.turfbooking.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class CloudinaryService {

    private final Cloudinary cloudinary;

    /**
     * Upload an image to Cloudinary under the given folder.
     * Returns the secure URL.
     */
    @SuppressWarnings("unchecked")
    public String uploadImage(MultipartFile file, String folder) throws IOException {
        Map<String, Object> params = ObjectUtils.asMap(
                "folder", "turf-booking/" + folder,
                "resource_type", "image",
                "overwrite", false
        );
        Map<String, Object> result = cloudinary.uploader().upload(file.getBytes(), params);
        String url = (String) result.get("secure_url");
        log.info("Uploaded image to Cloudinary: {}", url);
        return url;
    }

    /**
     * Delete an image from Cloudinary by its public ID.
     */
    @SuppressWarnings("unchecked")
    public void deleteImage(String publicId) throws IOException {
        cloudinary.uploader().destroy(publicId, ObjectUtils.emptyMap());
        log.info("Deleted image from Cloudinary: {}", publicId);
    }

    /**
     * Extract Cloudinary public ID from a secure URL.
     * e.g. https://res.cloudinary.com/demo/image/upload/v123/turf-booking/turfs/abc.jpg
     *   -> turf-booking/turfs/abc
     */
    public String extractPublicId(String url) {
        if (url == null) return null;
        try {
            String path = url.substring(url.indexOf("/image/upload/") + "/image/upload/".length());
            // Remove version segment if present (v1234/)
            if (path.matches("v\\d+/.*")) {
                path = path.substring(path.indexOf('/') + 1);
            }
            // Remove extension
            int dot = path.lastIndexOf('.');
            return dot > 0 ? path.substring(0, dot) : path;
        } catch (Exception e) {
            return null;
        }
    }
}
