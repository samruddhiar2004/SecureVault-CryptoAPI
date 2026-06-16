package com.securevault.fileencryptor;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class FileEncryptorApplication {
    public static void main(String[] args) {
        SpringApplication.run(FileEncryptorApplication.class, args);
        System.out.println("\n🚀 SPRING BOOT ENGINE IS LIVE ON PORT 8080!");
    }
}