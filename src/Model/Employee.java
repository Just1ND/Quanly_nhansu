package Model;

public class Employee {
    private int id;
    private String employeeCode;
    private String fullName;
    private String dateOfBirth;
    private String gender;
    private String hometown;
    private String phoneNumber;
    private String email;
    private String address;
    private String hireDate;
    private double salary;
    private String imagePath;
    private int departmentId;
    private int positionId;
    private Integer accountId;
    private String departmentName;
    private String positionName;
    
    public Employee() {}
    
    // Constructor cũ (compatibility)
    public Employee(int employeeID, String employeeName, String dateOfBirth, String gender, 
                   String hometown, String phoneNumber, String email, String address, 
                   String hireDate, double salary, String department, String position, 
                   String imagePath) {
        this.id = employeeID;
        this.employeeCode = String.valueOf(employeeID);
        this.fullName = employeeName;
        this.dateOfBirth = dateOfBirth;
        this.gender = gender;
        this.hometown = hometown;
        this.phoneNumber = phoneNumber;
        this.email = email;
        this.address = address;
        this.hireDate = hireDate;
        this.salary = salary;
        this.departmentName = department;
        this.positionName = position;
        this.imagePath = imagePath;
    }
    
    // Constructor cho database
    public Employee(int id, String employeeCode, String fullName, String dateOfBirth, 
                   String gender, String hometown, String phoneNumber, String email, 
                   String address, String hireDate, double salary, String imagePath,
                   int departmentId, int positionId, Integer accountId,
                   String departmentName, String positionName) {
        this.id = id;
        this.employeeCode = employeeCode;
        this.fullName = fullName;
        this.dateOfBirth = dateOfBirth;
        this.gender = gender;
        this.hometown = hometown;
        this.phoneNumber = phoneNumber;
        this.email = email;
        this.address = address;
        this.hireDate = hireDate;
        this.salary = salary;
        this.imagePath = imagePath;
        this.departmentId = departmentId;
        this.positionId = positionId;
        this.accountId = accountId;
        this.departmentName = departmentName;
        this.positionName = positionName;
    }
    
    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    
    public String getEmployeeCode() { return employeeCode; }
    public void setEmployeeCode(String employeeCode) { this.employeeCode = employeeCode; }
    
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    
    public String getDateOfBirth() { return dateOfBirth; }
    public void setDateOfBirth(String dateOfBirth) { this.dateOfBirth = dateOfBirth; }
    
    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }
    
    public String getHometown() { return hometown; }
    public void setHometown(String hometown) { this.hometown = hometown; }
    
    public String getPhoneNumber() { return phoneNumber; }
    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }
    
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    
    public String getHireDate() { return hireDate; }
    public void setHireDate(String hireDate) { this.hireDate = hireDate; }
    
    public double getSalary() { return salary; }
    public void setSalary(double salary) { this.salary = salary; }
    
    public String getImagePath() { return imagePath; }
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }
    
    public int getDepartmentId() { return departmentId; }
    public void setDepartmentId(int departmentId) { this.departmentId = departmentId; }
    
    public int getPositionId() { return positionId; }
    public void setPositionId(int positionId) { this.positionId = positionId; }
    
    public Integer getAccountId() { return accountId; }
    public void setAccountId(Integer accountId) { this.accountId = accountId; }
    
    public String getDepartmentName() { return departmentName; }
    public void setDepartmentName(String departmentName) { this.departmentName = departmentName; }
    
    public String getPositionName() { return positionName; }
    public void setPositionName(String positionName) { this.positionName = positionName; }
    
    // Compatibility methods
    public int getEmployeeID() { return id; }
    public void setEmployeeID(int employeeID) { this.id = employeeID; }
    
    public String getEmployeeName() { return fullName; }
    public void setEmployeeName(String employeeName) { this.fullName = employeeName; }
    
    public String getDepartment() { return departmentName; }
    public void setDepartment(String department) { this.departmentName = department; }
    
    public String getPosition() { return positionName; }
    public void setPosition(String position) { this.positionName = position; }
}