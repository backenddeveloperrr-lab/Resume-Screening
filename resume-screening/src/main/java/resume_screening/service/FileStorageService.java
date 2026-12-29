
package resume_screening.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FileStorageService {

    private final Path uploadPath;

    public FileStorageService(
            @Value("${app.file.upload-dir:uploads/resumes}")
            String uploadDir) {

        this.uploadPath = Path.of(uploadDir)
                .toAbsolutePath()
                .normalize();

        try {
            Files.createDirectories(uploadPath);
        } catch (IOException e) {
            throw new RuntimeException(
                    "Could not create upload directory", e);
        }
    }

    public String storeFile(MultipartFile file) {

        validateFile(file);

        String originalFilename = StringUtils.cleanPath(
                file.getOriginalFilename() == null
                        ? "resume"
                        : file.getOriginalFilename()
        );

        String extension = originalFilename.substring(
                originalFilename.lastIndexOf(".")).toLowerCase();

        String storedFilename = UUID.randomUUID() + extension;

        try {
            Path destination = uploadPath
                    .resolve(storedFilename)
                    .normalize();

            if (!destination.startsWith(uploadPath)) {
                throw new IllegalArgumentException(
                        "Invalid file path");
            }

            Files.copy(
                    file.getInputStream(),
                    destination,
                    StandardCopyOption.REPLACE_EXISTING
            );

            return destination.toString();

        } catch (IOException e) {
            throw new RuntimeException(
                    "Could not store the file", e);
        }
    }

    public void validateFile(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File is empty");
        }

        String originalFilename = StringUtils.cleanPath(
                file.getOriginalFilename() == null
                        ? "resume"
                        : file.getOriginalFilename()
        );

        if (originalFilename.contains("..")) {
            throw new IllegalArgumentException(
                    "Invalid file name");
        }

        String extension = "";

        int dotIndex = originalFilename.lastIndexOf(".");

        if (dotIndex >= 0) {
            extension = originalFilename.substring(dotIndex)
                    .toLowerCase();
        }

        if (!extension.equals(".pdf") && !extension.equals(".docx")) {

            throw new IllegalArgumentException(
                    "Only PDF and DOCX files are supported");
        }
    }
}
