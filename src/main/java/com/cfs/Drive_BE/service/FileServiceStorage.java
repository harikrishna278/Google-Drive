package com.cfs.Drive_BE.service;

import com.cfs.Drive_BE.entity.FileEntity;
import com.cfs.Drive_BE.repository.FileRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class FileServiceStorage {

    @Value("${file.upload-dir}")
    private String uploadDir;

    private final FileRepository fileRepository;

    public FileServiceStorage(FileRepository fileRepository) {
        this.fileRepository = fileRepository;
    }

    public String saveFile(MultipartFile file, Long parentFolderId) throws IOException {
        try {
            Path uploadPath = Paths.get(uploadDir);

            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }

            // File name
            String fileName = file.getOriginalFilename();
            if (fileName == null || fileName.isEmpty()) {
                throw new RuntimeException("Invalid file name");
            }

            Path filePath = uploadPath.resolve(fileName);
            Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

            // Metadata for DB
            FileEntity fileEntity = new FileEntity();
            fileEntity.setName(fileName);
            fileEntity.setPath(filePath.toString());
            fileEntity.setSize(file.getSize());
            fileEntity.setType("file");
            fileEntity.setParentFolderId(parentFolderId);
            fileEntity.setCreatedAt(LocalDateTime.now());

            fileRepository.save(fileEntity);

            return "File uploaded successfully";

        } catch (IOException e) {
            e.printStackTrace();
            throw new RuntimeException("Failed to upload file due to IO error");

        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("File upload failed");
        }
    }

//    public List<FileEntity> getFilesFolder(Long parentFolderId) throws IOException{
//        if (parentFolderId == null){
//            return fileRepository.findAll()
//                    .stream()
//                    .filter(f -> f.getParentFolderId() == null)
//                    .collect(Collectors.toList());
//        } else {
//            return fileRepository.findAll()
//                    .stream()
//                    .filter(f -> parentFolderId.equals(f.getParentFolderId()))
//                    .collect(Collectors.toList());
//        }
//    }


    public List<FileEntity> getFilesFolder(Long parentFolderId) {

        return fileRepository.findByParentFolderId(parentFolderId)
                .stream()
                .filter(file -> Files.exists(Paths.get(file.getPath())))
                .collect(Collectors.toList());
    }

    public FileEntity getFileById(Long id){
        return fileRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("File Not Found"));
    }

//    public void deleteById(Long id){
//        fileRepository.deleteById(id);
//    }

    public void deleteById(Long id) {
        FileEntity file = getFileById(id);

        try {
            Files.deleteIfExists(Paths.get(file.getPath()));
        } catch (IOException e) {
            throw new RuntimeException("Failed to delete file from disk");
        }

        fileRepository.deleteById(id);
    }

}
