package Model;

public class Account {
    private int id;
    private String username;
    private String password;
    private int accType;
    
    public Account() {}
    
    public Account(String username, String password) {
        this.username = username;
        this.password = password;
    }
    
    public Account(String username, String password, int accType) {
        this.username = username;
        this.password = password;
        this.accType = accType;
    }
    
    public Account(int id, String username, String password, int accType) {
        this.id = id;
        this.username = username;
        this.password = password;
        this.accType = accType;
    }
    
    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    
    public int getAccType() { return accType; }
    public void setAccType(int accType) { this.accType = accType; }
}