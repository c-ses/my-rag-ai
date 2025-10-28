package com.cs.controller;

import com.cs.entity.Result;
import com.cs.entity.vo.DirFileVO;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.annotations.Delete;
import org.dromara.x.file.storage.core.FileInfo;
import org.dromara.x.file.storage.core.FileStorageService;
import org.dromara.x.file.storage.core.get.ListFilesResult;
import org.dromara.x.file.storage.core.get.RemoteDirInfo;
import org.dromara.x.file.storage.core.upload.UploadPretreatment;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;
import java.util.List;

@RestController
@RequestMapping("/api/file")
@Slf4j
public class FileController {
    @Autowired
    private FileStorageService fileStorageService;

    @Value("${dromara.x-file-storage.local-plus[0].storage-path}")
    private String storagePath;

    @PostMapping("/newDir")
    public Result newDir(@RequestParam("path") String path) throws IOException {
        Path finalPath = Path.of(storagePath, path);
        if (!Files.exists(finalPath)) {
            Files.createDirectories(finalPath);
        }
        return Result.success(null);
    }

    @DeleteMapping
    public Result delete(@RequestParam("path") String path) throws IOException {
        Path filePath = Paths.get(storagePath, path);
        if (Files.exists(filePath)) {
            Files.walk(filePath)
                    .sorted(Comparator.reverseOrder()) // 先删除子文件/子目录
                    .forEach(p -> {
                        try {
                            Files.delete(p);
                        } catch (IOException e) {
                            throw new RuntimeException(e);
                        }
                    });
        }
        return Result.success(null);
    }

    @PostMapping("/upload")
    public Result upload(@RequestParam("file") MultipartFile[] files,
                         @RequestParam(value="path", required=false) String path) {
        if (files != null) {
            for (MultipartFile file : files) {
                UploadPretreatment uploadPretreatment = fileStorageService.of(file)
                        .setPlatform("local-plus-1");

                // 文件原始名称
                String originalName = file.getOriginalFilename();
                String finalName = originalName;

                // 在文件名后加 UUID，避免重名
                if (originalName != null) {
                    int dotIndex = originalName.lastIndexOf(".");
                    String namePart = dotIndex != -1 ? originalName.substring(0, dotIndex) : originalName;
                    String extPart = dotIndex != -1 ? originalName.substring(dotIndex) : "";
                    finalName = namePart + "_" + java.util.UUID.randomUUID() + extPart;
                }

                uploadPretreatment.setSaveFilename("/" + finalName); // 设置最终文件名
                if (path != null) {
                    uploadPretreatment.setPath(path);
                }
                uploadPretreatment.upload();
            }
        }
        return Result.success(null);
    }

    /**
     * 获取目录下的所有文件
     * @param path
     * @return
     */
    @GetMapping("/dir")
    public Result listDir(@RequestParam("path") String path) {
        ListFilesResult listFilesResult = fileStorageService.listFiles()
                .setPlatform("local-plus-1")
                .setPath(path)
                .listFiles();
        return Result.success(getDirVO(listFilesResult));
    }

    private DirFileVO getDirVO(ListFilesResult listFilesResult) {
        List<com.cs.entity.FileInfo> dirList = listFilesResult.getDirList().stream()
                .map(RemoteDirInfo -> {
                    com.cs.entity.FileInfo fileInfo = new com.cs.entity.FileInfo();
                    fileInfo.setPath(RemoteDirInfo.getPath());
                    fileInfo.setName(RemoteDirInfo.getName());
                    return fileInfo;
                }).toList();
        List<com.cs.entity.FileInfo> fileList = listFilesResult.getFileList().stream()
                .map(fileInfo -> {
                    com.cs.entity.FileInfo file = new com.cs.entity.FileInfo();
                    file.setPath(fileInfo.getPath());
                    file.setName(fileInfo.getFilename());
                    return file;
                }).toList();
        DirFileVO dirFileVO = new DirFileVO();
        dirFileVO.setDirList(dirList);
        dirFileVO.setFileList(fileList);
        dirFileVO.setPath(listFilesResult.getPath());
        return dirFileVO;
    }
}
