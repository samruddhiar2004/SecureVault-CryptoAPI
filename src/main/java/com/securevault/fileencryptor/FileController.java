package com.securevault.fileencryptor;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/files")
@CrossOrigin(origins = "*") // 🌟 FIX: This allows your React frontend to talk to your backend safely!
public class FileController {

    private static final String ALGORITHM = "AES";

    @Autowired
    private FileRepository fileRepository;

    // Helper method to convert ANY string password into a perfect 16-byte AES key
    private SecretKeySpec generateKey(String userPassword) throws Exception {
        byte[] keyBytes = userPassword.getBytes("UTF-8");
        MessageDigest sha = MessageDigest.getInstance("SHA-1");
        keyBytes = sha.digest(keyBytes);
        keyBytes = Arrays.copyOf(keyBytes, 16); // Use exactly 16 bytes for AES
        return new SecretKeySpec(keyBytes, ALGORITHM);
    }

    // 1. DYNAMIC ENCRYPTION WITH USER PASSWORD
    @PostMapping("/encrypt")
    public ResponseEntity<byte[]> encryptFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam("password") String password) {
        try {
            // Setup AES Cipher using the password PROVIDED BY THE USER
            SecretKeySpec keySpec = generateKey(password);
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, keySpec);
            
            byte[] encryptedData = cipher.doFinal(file.getBytes());

            // Save to database log
            FileHistory history = new FileHistory();
            history.setFileName(file.getOriginalFilename());
            history.setFileSize(file.getSize());
            history.setTimestamp(LocalDateTime.now());
            history.setStatus("ENCRYPTED WITH CUSTOM PASSWORD");
            fileRepository.save(history);

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"encrypted_" + file.getOriginalFilename() + "\"")
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .body(encryptedData);

        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    // 2. DYNAMIC DECRYPTION - ACCESS ONLY IF PASSWORD IS CORRECT
    @PostMapping("/decrypt")
    public ResponseEntity<byte[]> decryptFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam("password") String password) {
        try {
            // Setup AES Cipher using the password entered for unlocking
            SecretKeySpec keySpec = generateKey(password);
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, keySpec);
            
            // Try to decrypt. If the password is wrong, this line will crash automatically!
            byte[] decryptedData = cipher.doFinal(file.getBytes());

            String originalName = file.getOriginalFilename().replace("encrypted_", "");

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"restored_" + originalName + "\"")
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .body(decryptedData);

        } catch (Exception e) {
            // If password is wrong, cipher.doFinal throws an exception. We block access!
            return ResponseEntity.status(403).body("❌ ACCESS DENIED: Invalid Password Key!".getBytes());
        }
    }

    @GetMapping("/history")
    public List<FileHistory> getMigrationLogs() {
        return fileRepository.findAll();
    }
}