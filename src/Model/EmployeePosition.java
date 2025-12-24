package Model;

public class EmployeePosition {
    private int id;
    private String positionCode;
    private String positionName;
    private String notes;
    
    public EmployeePosition() {}
    
    // Constructor cũ (compatibility)
    public EmployeePosition(int idChucVu, String tenChucVu, String ghiChu) {
        this.id = idChucVu;
        this.positionCode = String.valueOf(idChucVu);
        this.positionName = tenChucVu;
        this.notes = ghiChu;
    }
    
    // Constructor cho database
    public EmployeePosition(int id, String positionCode, String positionName, String notes) {
        this.id = id;
        this.positionCode = positionCode;
        this.positionName = positionName;
        this.notes = notes;
    }
    
    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    
    public String getPositionCode() { return positionCode; }
    public void setPositionCode(String positionCode) { this.positionCode = positionCode; }
    
    public String getPositionName() { return positionName; }
    public void setPositionName(String positionName) { this.positionName = positionName; }
    
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    
    // Compatibility methods
    public int getIdChucVu() { return id; }
    public String getTenChucVu() { return positionName; }
    public String getGhiChu() { return notes; }
    
    public String[] dataRows(){
        return new String[]{String.valueOf(this.id), this.positionName, this.notes};
    }
    
    public String data(){
        return this.id + "," + this.positionName + "," + this.notes;
    }
}