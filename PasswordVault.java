import java.util.*;
import java.io.*;
import java.time.format.DateTimeFormatter;
import java.nio.file.*;

public class PasswordVault {
    private SecurityManager securityManager;
    private List<VaultEntry> entries;
    private Scanner scanner;
    private static final String VAULT_FILE = "vault.csv";
    private static final String CSV_HEADER = "service|username|encrypted_password|created|modified";
    
    public PasswordVault() {
        this.securityManager = new SecurityManager();
        this.entries = new ArrayList<>();
        this.scanner = new Scanner(System.in);
    }
    
    public void start() {
        System.out.println("🔐 Welcome to Secure Password Vault 🔐");
        System.out.println("=" .repeat(50));
        
        try {
            if (!initializeMasterPassword()) {
                System.out.println("❌ Authentication failed. Exiting...");
                return;
            }
            
            loadVault();
            showMainMenu();
            
        } catch (Exception e) {
            System.err.println("Critical error: " + e.getMessage());
            e.printStackTrace();
        } finally {
            securityManager.clearSensitiveData();
            System.out.println("\n👋 Goodbye! All sensitive data cleared from memory.");
        }
    }
    
    private boolean initializeMasterPassword() {
        try {
            File masterFile = new File("master.hash");
            
            if (!masterFile.exists()) {
                // Create new master password
                System.out.println("No master password found. Let's create one!");
                System.out.print("Enter NEW master password (min 8 characters): ");
                String newPassword = scanner.nextLine();
                
                if (newPassword.length() < 8) {
                    System.out.println("❌ Password must be at least 8 characters long!");
                    return false;
                }
                
                System.out.print("Confirm master password: ");
                String confirmPassword = scanner.nextLine();
                
                if (!newPassword.equals(confirmPassword)) {
                    System.out.println("❌ Passwords don't match!");
                    return false;
                }
                
                securityManager.createMasterPassword(newPassword);
                System.out.println("✅ Master password created successfully!");
                return true;
            } else {
                // Verify existing master password
                int attempts = 0;
                while (attempts < 3) {
                    System.out.print("Enter master password: ");
                    String password = scanner.nextLine();
                    
                    if (securityManager.initializeWithPassword(password)) {
                        System.out.println("✅ Authentication successful!");
                        return true;
                    } else {
                        attempts++;
                        System.out.println("❌ Incorrect password. Attempts left: " + (3 - attempts));
                    }
                }
                return false;
            }
        } catch (Exception e) {
            System.err.println("Error during initialization: " + e.getMessage());
            return false;
        }
    }
    
    private void showMainMenu() {
        while (true) {
            System.out.println("\n" + "=" .repeat(50));
            System.out.println("🏠 MAIN MENU");
            System.out.println("=" .repeat(50));
            System.out.println("1. ➕ Add New Password");
            System.out.println("2. 👀 View All Passwords");
            System.out.println("3. 🔍 Search Password");
            System.out.println("4. ✏️ Update Password");
            System.out.println("5. 🗑️ Delete Password");
            System.out.println("6. 🔑 Change Master Password");
            System.out.println("7. 🚪 Exit");
            System.out.print("Choose an option (1-7): ");
            
            String choice = scanner.nextLine();
            
            try {
                switch (choice) {
                    case "1":
                        addNewPassword();
                        break;
                    case "2":
                        viewAllPasswords();
                        break;
                    case "3":
                        searchPassword();
                        break;
                    case "4":
                        updatePassword();
                        break;
                    case "5":
                        deletePassword();
                        break;
                    case "6":
                        changeMasterPassword();
                        break;
                    case "7":
                        saveVault();
                        return;
                    default:
                        System.out.println("❌ Invalid option. Please try again.");
                }
            } catch (Exception e) {
                System.err.println("Error: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }
    
    private void addNewPassword() throws Exception {
        System.out.println("\n➕ ADD NEW PASSWORD");
        System.out.println("-".repeat(30));
        
        System.out.print("Service/Website: ");
        String service = scanner.nextLine();
        
        if (service.trim().isEmpty()) {
            System.out.println("❌ Service name cannot be empty!");
            return;
        }
        
        System.out.print("Username/Email: ");
        String username = scanner.nextLine();
        
        System.out.print("Password: ");
        String password = scanner.nextLine();
        
        // Encrypt the password
        String encryptedPassword = securityManager.encrypt(password);
        
        VaultEntry entry = new VaultEntry(service, username, encryptedPassword);
        entries.add(entry);
        
        saveVault();
        System.out.println("✅ Password saved successfully!");
    }
    
    private void viewAllPasswords() throws Exception {
        if (entries.isEmpty()) {
            System.out.println("📭 No passwords stored yet.");
            return;
        }
        
        System.out.println("\n👀 STORED PASSWORDS");
        System.out.println("=" .repeat(80));
        System.out.printf("%-20s %-25s %-20s%n", "Service", "Username", "Created");
        System.out.println("-".repeat(80));
        
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        
        for (int i = 0; i < entries.size(); i++) {
            VaultEntry entry = entries.get(i);
            System.out.printf("%d. %-18s %-23s %-18s%n", 
                i + 1, 
                truncate(entry.getService(), 18),
                truncate(entry.getUsername(), 23),
                entry.getCreated().format(formatter));
        }
        
        System.out.print("\nEnter entry number to view password (or 0 to go back): ");
        try {
            int choice = Integer.parseInt(scanner.nextLine());
            if (choice > 0 && choice <= entries.size()) {
                showPassword(entries.get(choice - 1));
            }
        } catch (NumberFormatException e) {
            System.out.println("❌ Invalid input.");
        }
    }
    
    private void showPassword(VaultEntry entry) throws Exception {
        System.out.println("\n🔓 PASSWORD DETAILS");
        System.out.println("-".repeat(40));
        System.out.println("Service: " + entry.getService());
        System.out.println("Username: " + entry.getUsername());
        
        String decryptedPassword = securityManager.decrypt(entry.getEncryptedPassword());
        System.out.println("Password: " + decryptedPassword);
        System.out.println("Created: " + entry.getCreated().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
        System.out.println("Modified: " + entry.getModified().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
        
        System.out.println("\n⚠️ Remember to clear this from screen after use!");
        System.out.print("Press Enter to continue...");
        scanner.nextLine();
        
        // Overwrite the decrypted password in memory
        decryptedPassword = null;
        System.gc();
    }
    
    private void searchPassword() throws Exception {
        System.out.print("\n🔍 Enter service name to search: ");
        String searchTerm = scanner.nextLine().toLowerCase();
        
        List<VaultEntry> results = new ArrayList<>();
        for (VaultEntry entry : entries) {
            if (entry.getService().toLowerCase().contains(searchTerm)) {
                results.add(entry);
            }
        }
        
        if (results.isEmpty()) {
            System.out.println("❌ No matching entries found.");
            return;
        }
        
        System.out.println("\n📋 SEARCH RESULTS");
        System.out.println("-".repeat(60));
        for (int i = 0; i < results.size(); i++) {
            VaultEntry entry = results.get(i);
            System.out.printf("%d. %-20s %-30s%n", 
                i + 1, entry.getService(), entry.getUsername());
        }
        
        System.out.print("\nEnter entry number to view password (or 0 to go back): ");
        try {
            int choice = Integer.parseInt(scanner.nextLine());
            if (choice > 0 && choice <= results.size()) {
                showPassword(results.get(choice - 1));
            }
        } catch (NumberFormatException e) {
            System.out.println("❌ Invalid input.");
        }
    }
    
    private void updatePassword() throws Exception {
        if (entries.isEmpty()) {
            System.out.println("📭 No passwords to update.");
            return;
        }
        
        viewAllPasswords();
        System.out.print("\n✏️ Enter entry number to update: ");
        
        try {
            int choice = Integer.parseInt(scanner.nextLine());
            if (choice > 0 && choice <= entries.size()) {
                VaultEntry entry = entries.get(choice - 1);
                
                System.out.print("New password: ");
                String newPassword = scanner.nextLine();
                
                String encryptedPassword = securityManager.encrypt(newPassword);
                entry.setEncryptedPassword(encryptedPassword);
                
                saveVault();
                System.out.println("✅ Password updated successfully!");
            }
        } catch (NumberFormatException e) {
            System.out.println("❌ Invalid input.");
        }
    }
    
    private void deletePassword() throws Exception {
        if (entries.isEmpty()) {
            System.out.println("📭 No passwords to delete.");
            return;
        }
        
        viewAllPasswords();
        System.out.print("\n🗑️ Enter entry number to delete: ");
        
        try {
            int choice = Integer.parseInt(scanner.nextLine());
            if (choice > 0 && choice <= entries.size()) {
                VaultEntry entry = entries.remove(choice - 1);
                saveVault();
                System.out.println("✅ Entry for '" + entry.getService() + "' deleted successfully!");
            }
        } catch (NumberFormatException e) {
            System.out.println("❌ Invalid input.");
        } catch (Exception e) {
            System.err.println("Error saving vault: " + e.getMessage());
        }
    }
    
    private void changeMasterPassword() throws Exception {
        System.out.println("\n🔑 CHANGE MASTER PASSWORD");
        System.out.println("-".repeat(40));
        
        System.out.print("Enter current master password: ");
        String currentPassword = scanner.nextLine();
        
        if (!securityManager.verifyMasterPassword(currentPassword)) {
            System.out.println("❌ Current password is incorrect!");
            return;
        }
        
        System.out.print("Enter NEW master password (min 8 characters): ");
        String newPassword = scanner.nextLine();
        
        if (newPassword.length() < 8) {
            System.out.println("❌ Password must be at least 8 characters long!");
            return;
        }
        
        System.out.print("Confirm new master password: ");
        String confirmPassword = scanner.nextLine();
        
        if (!newPassword.equals(confirmPassword)) {
            System.out.println("❌ Passwords don't match!");
            return;
        }
        
        // Re-encrypt all passwords with new key
        SecurityManager newSecurityManager = new SecurityManager();
        newSecurityManager.createMasterPassword(newPassword);
        
        // Decrypt and re-encrypt all entries
        for (VaultEntry entry : entries) {
            String decryptedPassword = securityManager.decrypt(entry.getEncryptedPassword());
            String reencryptedPassword = newSecurityManager.encrypt(decryptedPassword);
            entry.setEncryptedPassword(reencryptedPassword);
            
            // Clear decrypted password from memory
            decryptedPassword = null;
        }
        
        this.securityManager = newSecurityManager;
        saveVault();
        System.out.println("✅ Master password changed successfully!");
    }
    
    private void loadVault() {
        try {
            Path vaultPath = Paths.get(VAULT_FILE);
            if (!Files.exists(vaultPath)) {
                entries = new ArrayList<>();
                System.out.println("📁 No existing vault found. Starting with empty vault.");
                return;
            }
            
            List<String> lines = Files.readAllLines(vaultPath);
            if (lines.size() <= 1) { // Only header or empty
                entries = new ArrayList<>();
                return;
            }
            
            entries = new ArrayList<>();
            for (int i = 1; i < lines.size(); i++) { // Skip header
                String line = lines.get(i);
                if (line.trim().isEmpty()) continue;
                
                try {
                    String[] parts = line.split("\\|", -1); // -1 to keep trailing empty fields
                    if (parts.length >= 5) {
                        // Unescape the fields
                        String service = unescapeCSV(parts[0]);
                        String username = unescapeCSV(parts[1]);
                        String encryptedPassword = unescapeCSV(parts[2]);
                        String created = parts[3];
                        String modified = parts[4];
                        
                        VaultEntry entry = new VaultEntry(service, username, encryptedPassword, created, modified);
                        entries.add(entry);
                    }
                } catch (Exception e) {
                    System.err.println("❌ Error parsing line " + (i + 1) + ": " + e.getMessage());
                }
            }
            
            System.out.println("✅ Vault loaded successfully! Entries: " + entries.size());
            
        } catch (Exception e) {
            System.err.println("❌ Error loading vault: " + e.getMessage());
            entries = new ArrayList<>();
        }
    }
    
    private void saveVault() {
        try {
            List<String> lines = new ArrayList<>();
            lines.add(CSV_HEADER);
            
            for (VaultEntry entry : entries) {
                lines.add(entry.toCSV());
            }
            
            Files.write(Paths.get(VAULT_FILE), lines);
            System.out.println("💾 Vault saved successfully! Entries: " + entries.size());
            
        } catch (Exception e) {
            System.err.println("❌ Error saving vault: " + e.getMessage());
            throw new RuntimeException("Failed to save vault", e);
        }
    }
    
    private String unescapeCSV(String value) {
        if (value == null) return "";
        return value.replace("\\|", "|").replace("\\n", "\n").replace("\\r", "\r");
    }
    
    private String truncate(String str, int length) {
        if (str == null || str.length() <= length) {
            return str;
        }
        return str.substring(0, length - 3) + "...";
    }
    
    public static void main(String[] args) {
        PasswordVault vault = new PasswordVault();
        vault.start();
    }
}