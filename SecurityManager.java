import javax.crypto.*;
import javax.crypto.spec.*;
import java.security.*;
import java.util.Base64;
import java.io.*;
import java.util.*;

public class SecurityManager {
    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final int KEY_LENGTH = 256;
    private static final int SALT_LENGTH = 16;
    private static final int IV_LENGTH = 12;
    private static final int TAG_LENGTH = 128;
    private static final int ITERATIONS = 100000;
    
    private SecretKey secretKey;
    private boolean authenticated = false;
    
    // Master password verification
    public boolean verifyMasterPassword(String inputPassword) {
        try {
            File hashFile = new File("master.hash");
            if (!hashFile.exists()) {
                return false;
            }
            String storedHash = "";
            try (Scanner sc = new Scanner(hashFile)) {
                if (sc.hasNextLine()) {
                    storedHash = sc.nextLine();
                }
            }
            String inputHash = hashPassword(inputPassword);
            
            return storedHash.equals(inputHash);
        } catch (Exception e) {
            System.err.println("Error verifying master password: " + e.getMessage());
            return false;
        }
    }
    
    // Create new master password
    public void createMasterPassword(String masterPassword) throws Exception {
        if (masterPassword.length() < 8) {
            throw new IllegalArgumentException("Master password must be at least 8 characters long");
        }
        
        String passwordHash = hashPassword(masterPassword);
        try (PrintWriter out = new PrintWriter("master.hash")) {
            out.println(passwordHash);
        }
        
        // Generate encryption key from master password
        generateKeyFromPassword(masterPassword);
        authenticated = true;
    }
    
    // Initialize with master password
    public boolean initializeWithPassword(String masterPassword) throws Exception {
        if (verifyMasterPassword(masterPassword)) {
            generateKeyFromPassword(masterPassword);
            authenticated = true;
            return true;
        }
        return false;
    }
    
    // Password hashing using PBKDF2
    private String hashPassword(String password) throws Exception {
        SecureRandom random = new SecureRandom();
        byte[] salt = new byte[SALT_LENGTH];
        random.nextBytes(salt);
        
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH);
        SecretKeyFactory skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
        byte[] hash = skf.generateSecret(spec).getEncoded();
        
        return Base64.getEncoder().encodeToString(salt) + ":" + 
               Base64.getEncoder().encodeToString(hash);
    }
    
    // Generate encryption key from master password
    private void generateKeyFromPassword(String password) throws Exception {
        File saltFile = new File("key.salt");
        byte[] salt;
        
        if (saltFile.exists()) {
            // Read existing salt
            try (Scanner sc = new Scanner(saltFile)) {
                if (sc.hasNextLine()) {
                    String storedSalt = sc.nextLine();
                    salt = Base64.getDecoder().decode(storedSalt);
                } else {
                    throw new IOException("Salt file is empty");
                }
            }
        } else {
            // Generate new salt
            SecureRandom random = new SecureRandom();
            salt = new byte[SALT_LENGTH];
            random.nextBytes(salt);
            
            // Store salt
            try (PrintWriter out = new PrintWriter(saltFile)) {
                out.println(Base64.getEncoder().encodeToString(salt));
            }
        }
        
        // Derive key using PBKDF2
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH);
        SecretKeyFactory skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
        byte[] keyBytes = skf.generateSecret(spec).getEncoded();
        
        secretKey = new SecretKeySpec(keyBytes, "AES");
    }
    
    // Encrypt data
    public String encrypt(String plaintext) throws Exception {
        if (!authenticated) {
            throw new SecurityException("Not authenticated");
        }
        
        byte[] iv = new byte[IV_LENGTH];
        SecureRandom random = new SecureRandom();
        random.nextBytes(iv);
        
        Cipher cipher = Cipher.getInstance(ALGORITHM);
        GCMParameterSpec spec = new GCMParameterSpec(TAG_LENGTH, iv);
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, spec);
        
        byte[] ciphertext = cipher.doFinal(plaintext.getBytes());
        byte[] combined = new byte[iv.length + ciphertext.length];
        
        System.arraycopy(iv, 0, combined, 0, iv.length);
        System.arraycopy(ciphertext, 0, combined, iv.length, ciphertext.length);
        
        return Base64.getEncoder().encodeToString(combined);
    }
    
    // Decrypt data
    public String decrypt(String encryptedData) throws Exception {
        if (!authenticated) {
            throw new SecurityException("Not authenticated");
        }
        
        byte[] combined = Base64.getDecoder().decode(encryptedData);
        byte[] iv = Arrays.copyOfRange(combined, 0, IV_LENGTH);
        byte[] ciphertext = Arrays.copyOfRange(combined, IV_LENGTH, combined.length);
        
        Cipher cipher = Cipher.getInstance(ALGORITHM);
        GCMParameterSpec spec = new GCMParameterSpec(TAG_LENGTH, iv);
        cipher.init(Cipher.DECRYPT_MODE, secretKey, spec);
        
        byte[] plaintext = cipher.doFinal(ciphertext);
        return new String(plaintext);
    }
    
    // Clear sensitive data from memory
    public void clearSensitiveData() {
        if (secretKey != null) {
            // Overwrite the key bytes
            byte[] keyBytes = secretKey.getEncoded();
            Arrays.fill(keyBytes, (byte) 0);
        }
        authenticated = false;
    }
    
    public boolean isAuthenticated() {
        return authenticated;
    }
}