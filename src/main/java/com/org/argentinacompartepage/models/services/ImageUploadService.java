package com.org.argentinacompartepage.models.services;

import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * Stores an uploaded image somewhere public and returns the URL to show it.
 */
public interface ImageUploadService {

    /**
     * @return the public URL of the stored image
     * @throws IOException when the image could not be stored; the message is safe to show to an admin
     */
    String upload(MultipartFile image) throws IOException;
}
