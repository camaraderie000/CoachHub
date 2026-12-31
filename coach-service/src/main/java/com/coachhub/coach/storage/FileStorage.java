package com.coachhub.coach.storage;

import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

public interface FileStorage {

    StoredFile upload(MultipartFile file);

    byte[] download(UUID fileKey);

    void delete(UUID fileKey);
}