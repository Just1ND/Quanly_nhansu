package Model;

public class Department {
    private int id;
    private String departmentCode;
    private String departmentName;
    private String address;
    private String phoneNumber;
    private String notes;
    
    public Department() {}
    
    // Constructor cho database
    public Department(int id, String departmentCode, String departmentName, String address, String phoneNumber, String notes) {
        this.id = id;
        this.departmentCode = departmentCode;
        this.departmentName = departmentName;
        this.address = address;
        this.phoneNumber = phoneNumber;
        this.notes = notes;
    }
    
    // Constructor cũ (compatibility)
    public Department(int idPhongBan, String tenPhongBan, String diaChi, String sdtPhong, String ghiChu) {
        this.id = idPhongBan;
        this.departmentCode = String.valueOf(idPhongBan);
        this.departmentName = tenPhongBan;
        this.address = diaChi;
        this.phoneNumber = sdtPhong;
        this.notes = ghiChu;
    }
    
    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    
    public String getDepartmentCode() { return departmentCode; }
    public void setDepartmentCode(String departmentCode) { this.departmentCode = departmentCode; }
    
    public String getDepartmentName() { return departmentName; }
    public void setDepartmentName(String departmentName) { this.departmentName = departmentName; }
    
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    
    public String getPhoneNumber() { return phoneNumber; }
    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }
    
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    
    // Compatibility methods
    public int getIdPhongBan() { return id; }
    public String getTenPhongBan() { return departmentName; }
    public String getDiaChi() { return address; }
    public String getSdtPhong() { return phoneNumber; }
    public String getGhiChu() { return notes; }
}