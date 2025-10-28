package com.cs.entity.vo;

import com.cs.entity.FileInfo;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class DirFileVO {
    private List<FileInfo> dirList;
    private List<FileInfo> fileList;
    private String path = "";
}
