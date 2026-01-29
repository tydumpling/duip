package com.diup.chat.controller;

import com.diup.chat.service.impl.FileStorageServiceImpl;
import jakarta.annotation.Resource;
import org.springblade.core.tool.api.R;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * 文件上传到minio
 *
 * @author liuxu
 * @date 2025/6/17
 * @description
 */
@RestController
@RequestMapping("/noauth/data/file")
// 提供文件上传相关接口服务
public class FileUploadController {

    /**
     * 文件存储服务实现类，提供文件上传到MinIO的功能
     */
    @Resource
    private FileStorageServiceImpl fileStorageService;

    /**
     * 文件上传
     *
     * @param file 文件对象
     * @return
     */
    @RequestMapping("/upload")
    public R<String> upload(@RequestParam(value = "file", required = true) MultipartFile file) throws IOException {
//      将文件上传到minio并返回url
        // 调用文件存储服务上传文件并获取URL
        String url = fileStorageService.uploadFile(file);
        // 返回包含文件URL的响应结果
        return R.data(url);
    }
}
