import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class VaultEntry {
    private String service;
    private String username;
    private String encryptedPassword;
    private LocalDateTime created;
    private LocalDateTime modified;
    
    public VaultEntry(String service, String username, String encryptedPassword) {
        this.service = service;
        this.username = username;
        this.encryptedPassword = encryptedPassword;
        this.created = LocalDateTime.now();
        this.modified = LocalDateTime.now();
    }
    
    // Constructor for loading from CSV
    public VaultEntry(String service, String username, String encryptedPassword, 
                     String created, String modified) {
        this.service = service;
        this.username = username;
        this.encryptedPassword = encryptedPassword;
        this.created = LocalDateTime.parse(created, DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        this.modified = LocalDateTime.parse(modified, DateTimeFormatter.ISO_LOCAL_DATE_TIME);
    }
    
    // Getters and setters
    public String getService() { return service; }
    public String getUsername() { return username; }
    public String getEncryptedPassword() { return encryptedPassword; }
    public void setEncryptedPassword(String encryptedPassword) { 
        this.encryptedPassword = encryptedPassword;
        this.modified = LocalDateTime.now();
    }
    public LocalDateTime getCreated() { return created; }
    public LocalDateTime getModified() { return modified; }
    
    // Convert to CSV format
    public String toCSV() {
        return String.format("%s|%s|%s|%s|%s",
            escapeCSV(service),
            escapeCSV(username),
            escapeCSV(encryptedPassword),
            created.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
            modified.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
    }
    
    // Escape CSV special characters
    private String escapeCSV(String value) {
        if (value == null) return "";
        // Escape pipes and newlines
        return value.replace("|", "\\|").replace("\n", "\\n").replace("\r", "\\r");
    }
    
    @Override
    public String toString() {
        return String.format("Service: %s | Username: %s | Created: %s", 
                           service, username, created.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
    }
}