package com.cs.file;

import org.dromara.x.file.storage.core.FileInfo;
import org.dromara.x.file.storage.core.FileStorageProperties;
import org.dromara.x.file.storage.core.FileStorageService;
import org.dromara.x.file.storage.core.get.ListFilesPretreatment;
import org.dromara.x.file.storage.core.get.ListFilesResult;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
public class Tests {

    // 注入 local-plus-1 对应的 storage-path
    @Value("${dromara.x-file-storage.local-plus[0].storage-path}")
    private String storagePath;

    @Autowired
    private FileStorageService fileStorageService;


    @Test
    public void testListFiles() {
        ListFilesResult listFilesResult = fileStorageService
                .listFiles()                      // 构造预处理
                .setPlatform("local-plus-1")       // 指定平台标识
                .setPath("/3")                       // 可指定子路径，空代表根目录
                .listFiles();

        listFilesResult.getDirList().forEach(System.out::println);

    }

    @Test
    public void test2(){
        System.out.println(storagePath);
    }


}
