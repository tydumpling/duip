package com.diup.chat.service.impl;

import jakarta.annotation.Resource;
import org.springblade.core.oss.MinioTemplate;
import org.springblade.core.oss.model.BladeFile;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * 文件处理
 * @author liuxu
 * @date 2025/6/17
 * @description 文件存储服务实现类，用于处理文件上传到MinIO等操作
 */
@Service
public class FileStorageServiceImpl {

    /**
     * MinIO模板类，用于与MinIO对象存储服务进行交互
     */
    @Resource
    private MinioTemplate minioTemplate;

    /**
     * 存储桶名称，从配置文件中获取
     */
    @Value("${oss.bucket-name}")
    private String bucketName;

    /**
     * 上传文件到MinIO服务器并返回文件访问URL。
     *
     * @param file 需要上传的MultipartFile文件对象
     * @return 返回文件的访问URL字符串
     * @throws IOException 如果在文件上传过程中发生IO异常，则抛出该异常
     */
    public String uploadFile(MultipartFile file) throws IOException {
        // 调用MinIO模板的putFile方法将文件上传到指定的存储桶中
        BladeFile bladeFile = minioTemplate.putFile(bucketName, file.getOriginalFilename(), file.getInputStream());
        // 4. 返回文件访问URL
        return bladeFile.getLink();
    }
}
