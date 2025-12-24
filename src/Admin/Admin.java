package Admin;

import Model.Account;
import Model.DayStatus;
import Model.ESalary;
import javax.swing.*;
import javax.swing.JRadioButton;
import javax.swing.ButtonGroup;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.Desktop;
import Model.Department;
import View.Login;
import Model.Employee;
import Model.EmployeePosition;
import java.util.List;
import java.util.ArrayList;
import java.awt.Image;
import javax.swing.JOptionPane;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.Locale;
import java.time.DayOfWeek;
import java.util.Calendar;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.ImageIcon;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.border.LineBorder;
import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.util.LinkedList;
import java.io.BufferedReader;
import java.io.FileReader;
import java.text.MessageFormat;
import java.time.LocalDate;
import javax.annotation.processing.FilerException;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.event.DocumentListener;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;

// Thêm imports cho SQL
import Controller.DatabaseConnection;
import java.sql.*;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.HashMap;
import java.util.Map;
import java.util.Vector;

public class Admin extends javax.swing.JFrame {

    private static final String EMAIL_PATTERN = "^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$";
    private static final String DATE_PATTERN = "^\\d{2}/\\d{2}/\\d{4}$";
    private boolean checkImg;
    private String getFileName;
    private List<Employee> employeesList = new ArrayList<>();
    private List<Department> departmentList = new ArrayList<>();
    private List<EmployeePosition> positionList = new ArrayList<>();
    private List<ESalary> esList = new ArrayList<>();
    private List<Account> accountList = new ArrayList<>();
    private Map<Integer, String> employeeAccountMap = new HashMap<>(); // Cache username
    private DefaultTableModel employeeModel;
    private DefaultTableModel departmentModel;
    private DefaultTableModel SEModel;
    private DefaultTableModel accountModel;
    private int srIndex;
    private DefaultTableModel model;
    private JPopupMenu suggestionPopup;
    private boolean isSelectingSuggestion = false;
    
    private Connection conn;
    private int currentAccountId;

    public Admin(int accountId) {
        this.currentAccountId = accountId;
        
        // === 1. KHỞI TẠO GIAO DIỆN (GUI) ===
        // 1. KHỞI TẠO GIAO DIỆN (GUI)
        initComponents();
        
        // Chỉ bật tính năng sắp xếp cho cột "Mã nhân viên" (index 0)
        DefaultTableModel empModel = (DefaultTableModel) tableEmployee.getModel();
        javax.swing.table.TableRowSorter<DefaultTableModel> empSorter = new javax.swing.table.TableRowSorter<>(empModel);
        tableEmployee.setRowSorter(empSorter);
        for (int i = 0; i < tableEmployee.getColumnCount(); i++) {
            if (i != 0) empSorter.setSortable(i, false);
        }
        
        // Chỉ bật tính năng sắp xếp cho cột "Số phòng" (index 0)
        DefaultTableModel dpmModel = (DefaultTableModel) tableDepartment.getModel();
        javax.swing.table.TableRowSorter<DefaultTableModel> dpmSorter = new javax.swing.table.TableRowSorter<>(dpmModel);
        tableDepartment.setRowSorter(dpmSorter);
        for (int i = 0; i < tableDepartment.getColumnCount(); i++) {
            // Chỉ cho phép sắp xếp cột đầu tiên (Số phòng)
            if (i != 0) dpmSorter.setSortable(i, false);
        }
        
        suggestionPopup = new JPopupMenu();
        
        // === 2. KẾT NỐI CƠ SỞ DỮ LIỆU ===
        conn = DatabaseConnection.getConnection();
        
        // === 3. KHỞI TẠO DỮ LIỆU CHO CÁC Ô CHỌN (COMBOBOX) ===
        initializeComboBoxes();
        
        // === 4. TẢI DỮ LIỆU TỪ DB VÀO CÁC DANH SÁCH (LIST) ===
        loadDataFromDatabase();
        
        // === 5. HIỂN THỊ DỮ LIỆU LÊN CÁC BẢNG (JTABLE) ===
        updateSETable(esList);
        updateEmployeeTable(employeesList);
        updateDepartmentTable(departmentList);
        updateAccountTable(accountList);
        
        // === 6. CẬP NHẬT COMBOBOX PHÒNG BAN TRONG TAB NHÂN VIÊN ===
        if (CbxDepartmentFromET != null) {
            insertCbxDepartmentFromEmployeeTable();
        }
        
        // === 7. LẮNG NGHE CÁC SỰ KIỆN (TÌM KIẾM, CLICK...) ===
        setupEventListeners();
    }
    
    private void initializeComboBoxes() {
        // Kiểm tra null trước khi sử dụng
        if (birthDay != null) {
            insertCbxDay();
        } else {
            System.out.println("Warning: birthDay is null");
        }
        
        if (birthMonth != null) {
            insertCbxMonth();
        } else {
            System.out.println("Warning: birthMonth is null");
        }
        
        if (birthYear != null) {
            insertCbxYear();
        } else {
            System.out.println("Warning: birthYear is null");
        }
        
        if (cmbHireDay != null) {
            initHireDateComboboxes();
        }
    }
    
    private void loadDataFromDatabase() {
        // Hàm điều phối việc tải toàn bộ dữ liệu cần thiết
        loadEmployees();
        loadDepartments();
        loadPositions();
        loadAccounts();
        // Mặc định load tháng hiện tại
        LocalDate now = LocalDate.now();
        loadWorkSchedules(now.getMonthValue(), now.getYear());
    }
    
    private void setupEventListeners() {
        // Lắng nghe sự kiện nhập liệu ô tìm kiếm nhân viên (Real-time search)
        // Listener cho tìm kiếm nhân viên
        if (txtFindEmployee != null) {
            txtFindEmployee.getDocument().addDocumentListener(new DocumentListener() {
                @Override
                public void insertUpdate(DocumentEvent e) {
                    if (!isSelectingSuggestion) {
                        searchEmployee();
                        updateSearchSuggestions(txtFindEmployee.getText().trim());
                    }
                }

                @Override
                public void changedUpdate(DocumentEvent e) {
                    if (!isSelectingSuggestion) {
                        searchEmployee();
                        updateSearchSuggestions(txtFindEmployee.getText().trim());
                    }
                }

                @Override
                public void removeUpdate(DocumentEvent e) {
                    if (!isSelectingSuggestion) {
                        searchEmployee();
                        updateSearchSuggestions(txtFindEmployee.getText().trim());
                    }
                }
            });
        }
        
        // Listener cho tìm kiếm phòng ban
        if (txtFindDepartment != null) {
            txtFindDepartment.getDocument().addDocumentListener(new DocumentListener() {
                @Override
                public void insertUpdate(DocumentEvent e) {
                    searchDepartment();
                }

                @Override
                public void changedUpdate(DocumentEvent e) {
                    searchDepartment();
                }

                @Override
                public void removeUpdate(DocumentEvent e) {
                    searchDepartment();
                }
            });
        }
        
        // Listener cho bảng ES
        if (tableES != null) {
            tableES.getSelectionModel().addListSelectionListener(new ListSelectionListener() {
                @Override
                public void valueChanged(ListSelectionEvent e) {
                    upload();
                }
            });
        }
    }
    
    // Hiển thị popup gợi ý khi gõ vào ô tìm kiếm
    private void updateSearchSuggestions(String query) {
        suggestionPopup.setVisible(false);
        suggestionPopup.removeAll();

        if (query.isEmpty()) return;

        int count = 0;
        for (Employee e : employeesList) {
            // Tìm kiếm theo Tên hoặc Mã nhân viên
            if (e.getFullName().toLowerCase().contains(query.toLowerCase()) ||
                e.getEmployeeCode().toLowerCase().contains(query.toLowerCase())) {
                
                String text = e.getFullName() + " (" + e.getEmployeeCode() + ")";
                JMenuItem item = new JMenuItem(text);
                
                // Xử lý khi chọn gợi ý
                item.addActionListener(evt -> {
                    isSelectingSuggestion = true; // Bật cờ để không kích hoạt lại listener
                    txtFindEmployee.setText(e.getFullName()); // Điền tên vào ô tìm kiếm
                    suggestionPopup.setVisible(false);
                    searchEmployee(); // Lọc bảng theo lựa chọn
                    isSelectingSuggestion = false; // Tắt cờ
                });
                
                suggestionPopup.add(item);
                count++;
            }
            if (count >= 5) break; // Giới hạn hiển thị 5 gợi ý đầu tiên
        }

        if (count > 0) {
            // Hiển thị popup ngay dưới thanh tìm kiếm
            suggestionPopup.show(txtFindEmployee, 0, txtFindEmployee.getHeight());
            txtFindEmployee.requestFocus(); // Giữ focus ở ô nhập liệu
        }
    }
    
    // Tải danh sách nhân viên từ DB (kết hợp thông tin phòng ban, chức vụ, tài khoản)
private void loadEmployees() {
    employeesList.clear();
    employeeAccountMap.clear(); // Xóa cache cũ
    String query = "SELECT e.*, d.department_name, p.position_name, a.username " +
                  "FROM employee e " +
                  "LEFT JOIN department d ON e.department_id = d.id " +
                  "LEFT JOIN positions p ON e.position_id = p.id " +
                  "LEFT JOIN account a ON e.account_id = a.id " +
                  "ORDER BY e.employee_code";
    
    try (Statement stmt = conn.createStatement();
         ResultSet rs = stmt.executeQuery(query)) {
        
        while (rs.next()) {
            // Convert date to string
            String dob = rs.getDate("date_of_birth") != null ? 
                formatDate(rs.getDate("date_of_birth")) : "";
            String hireDate = rs.getDate("hire_date") != null ? 
                formatDate(rs.getDate("hire_date")) : "";
            
            Employee e = new Employee(
                rs.getInt("id"),
                rs.getString("employee_code"),
                rs.getString("full_name"),
                dob,
                rs.getString("gender"),
                rs.getString("hometown"),
                rs.getString("phone_number"),
                rs.getString("email"),
                rs.getString("address"),
                hireDate,
                rs.getDouble("salary"),
                rs.getString("image_path"),
                rs.getInt("department_id"),
                rs.getInt("position_id"),
                rs.getObject("account_id") != null ? rs.getInt("account_id") : null,
                rs.getString("department_name"),
                rs.getString("position_name")
            );
            employeesList.add(e);
            
            // Lưu username vào map để dùng sau này, tránh query lại
            if (e.getAccountId() != null) {
                employeeAccountMap.put(e.getAccountId(), rs.getString("username"));
            }
        }
        System.out.println("Loaded " + employeesList.size() + " employees from database");
        
        // Cập nhật table với thêm cột tài khoản
        updateEmployeeTableWithAccount(employeesList);
    } catch (SQLException ex) {
        Logger.getLogger(Admin.class.getName()).log(Level.SEVERE, null, ex);
        JOptionPane.showMessageDialog(null, "Lỗi tải dữ liệu nhân viên: " + ex.getMessage());
    }
}

// Cập nhật bảng nhân viên trên giao diện
private void updateEmployeeTableWithAccount(List<Employee> x) {
    employeeModel = (DefaultTableModel) tableEmployee.getModel();
    employeeModel.setRowCount(0);
    
    // Thêm cột Tài khoản nếu chưa có
    if (employeeModel.getColumnCount() < 14) {
        employeeModel.addColumn("Tài khoản");
    }
    
    for (Employee e : x) {
        // Lấy username từ account_id
        String username = employeeAccountMap.get(e.getAccountId());
        
        String[] dataRow = {
            String.valueOf(e.getId()),
            e.getFullName(),
            e.getDateOfBirth(),
            e.getGender(),
            e.getHometown(),
            e.getPhoneNumber(),
            e.getEmail(),
            e.getAddress(),
            e.getHireDate(),
            String.valueOf(e.getSalary()),
            e.getDepartmentName(),
            e.getPositionName(),
            e.getImagePath(),
            username != null ? username : "Chưa gán"
        };
        employeeModel.addRow(dataRow);
    }
}

    private void loadDepartments() {
        departmentList.clear();
        String query = "SELECT * FROM department ORDER BY department_name";
        
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            
            while (rs.next()) {
                Department d = new Department(
                    rs.getInt("id"),
                    rs.getString("department_code"),
                    rs.getString("department_name"),
                    rs.getString("address"),
                    rs.getString("phone_number"),
                    rs.getString("notes")
                );
                departmentList.add(d);
            }
            System.out.println("Loaded " + departmentList.size() + " departments from database");
        } catch (SQLException ex) {
            Logger.getLogger(Admin.class.getName()).log(Level.SEVERE, null, ex);
            JOptionPane.showMessageDialog(null, "Lỗi tải dữ liệu phòng ban: " + ex.getMessage());
        }
    }
    
    private void loadPositions() {
        positionList.clear();
        String query = "SELECT * FROM positions ORDER BY position_name";
        
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            
            while (rs.next()) {
                EmployeePosition p = new EmployeePosition(
                    rs.getInt("id"),
                    rs.getString("position_code"),
                    rs.getString("position_name"),
                    rs.getString("notes")
                );
                positionList.add(p);
            }
            System.out.println("Loaded " + positionList.size() + " positions from database");
        } catch (SQLException ex) {
            Logger.getLogger(Admin.class.getName()).log(Level.SEVERE, null, ex);
        }
    }
    
    private void loadAccounts() {
        accountList.clear();
        String query = "SELECT * FROM account ORDER BY username";
        
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            
            while (rs.next()) {
                Account acc = new Account(
                    rs.getInt("id"),
                    rs.getString("username"),
                    rs.getString("password"),
                    rs.getInt("account_type")
                );
                accountList.add(acc);
            }
            System.out.println("Loaded " + accountList.size() + " accounts from database");
        } catch (SQLException ex) {
            Logger.getLogger(Admin.class.getName()).log(Level.SEVERE, null, ex);
            JOptionPane.showMessageDialog(null, "Lỗi tải dữ liệu tài khoản: " + ex.getMessage());
        }
    }
    
    // Tải dữ liệu chấm công theo tháng/năm
    private void loadWorkSchedules(int month, int year) {
        esList.clear();
        String query = "SELECT e.id, e.full_name, ws.work_date, ws.status " +
                      "FROM employee e " +
                      "LEFT JOIN work_schedule ws ON e.id = ws.employee_id " +
                      "WHERE ws.work_date IS NOT NULL ";
        
        if (month > 0) {
            query += " AND MONTH(ws.work_date) = " + month;
        }
        if (year > 0) {
            query += " AND YEAR(ws.work_date) = " + year;
        }
        
        query += " ORDER BY e.full_name, ws.work_date";
        
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            
            Map<Integer, List<DayStatus>> scheduleMap = new HashMap<>();
            Map<Integer, String> employeeNames = new HashMap<>();
            
            while (rs.next()) {
                int empId = rs.getInt("id");
                String empName = rs.getString("full_name");
                LocalDate workDate = rs.getDate("work_date").toLocalDate();
                String status = rs.getString("status");
                
                employeeNames.put(empId, empName);
                
                if (!scheduleMap.containsKey(empId)) {
                    scheduleMap.put(empId, new ArrayList<>());
                }
                scheduleMap.get(empId).add(new DayStatus(workDate, status));
            }
            
            for (Map.Entry<Integer, List<DayStatus>> entry : scheduleMap.entrySet()) {
                String empName = employeeNames.get(entry.getKey());
                if (empName != null) {
                    esList.add(new ESalary(entry.getKey(), empName, entry.getValue()));
                }
            }
            
            System.out.println("Loaded " + esList.size() + " work schedules from database");
        } catch (SQLException ex) {
            Logger.getLogger(Admin.class.getName()).log(Level.SEVERE, null, ex);
        }
    }
    
    private void initESalary(){
        LocalDate now = LocalDate.now();
        loadWorkSchedules(now.getMonthValue(), now.getYear());
    }
    
    private void filterSalary() {
        String monthStr = (String) cmbSalaryMonth.getSelectedItem();
        String yearStr = (String) cmbSalaryYear.getSelectedItem();
        
        int month = "Tất cả".equals(monthStr) ? 0 : Integer.parseInt(monthStr);
        int year = "Tất cả".equals(yearStr) ? 0 : Integer.parseInt(yearStr);
        
        loadWorkSchedules(month, year);
        updateSETable(esList);
    }
    
    // Xuất bảng lương ra file Excel (CSV)
    private void exportSalaryToExcel() {
        if (tableES.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "Không có dữ liệu để xuất!");
            return;
        }

        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Lưu bảng lương");
        fileChooser.setFileFilter(new FileNameExtensionFilter("CSV File (*.csv)", "csv"));
        fileChooser.setSelectedFile(new File("BangLuong.csv"));

        int userSelection = fileChooser.showSaveDialog(this);
        if (userSelection == JFileChooser.APPROVE_OPTION) {
            File fileToSave = fileChooser.getSelectedFile();
            if (!fileToSave.getName().toLowerCase().endsWith(".csv")) {
                fileToSave = new File(fileToSave.getParentFile(), fileToSave.getName() + ".csv");
            }

            try (BufferedWriter writer = new BufferedWriter(new java.io.OutputStreamWriter(new java.io.FileOutputStream(fileToSave), java.nio.charset.StandardCharsets.UTF_8))) {
                // Ghi BOM để Excel nhận diện đúng UTF-8 (Tiếng Việt)
                writer.write("\ufeff"); 
                
                DefaultTableModel model = (DefaultTableModel) tableES.getModel();
                
                // Ghi tiêu đề cột
                for (int i = 0; i < model.getColumnCount(); i++) {
                    writer.write(model.getColumnName(i));
                    if (i < model.getColumnCount() - 1) writer.write(",");
                }
                writer.newLine();

                // Ghi dữ liệu dòng
                for (int i = 0; i < model.getRowCount(); i++) {
                    for (int j = 0; j < model.getColumnCount(); j++) {
                        Object valObj = model.getValueAt(i, j);
                        String val = valObj != null ? valObj.toString() : "";
                        // Xử lý các ký tự đặc biệt trong CSV (dấu phẩy, dấu ngoặc kép)
                        if (val.contains(",") || val.contains("\"") || val.contains("\n")) {
                            val = "\"" + val.replace("\"", "\"\"") + "\"";
                        }
                        writer.write(val);
                        if (j < model.getColumnCount() - 1) writer.write(",");
                    }
                    writer.newLine();
                }
                
                int open = JOptionPane.showConfirmDialog(this, "Xuất file thành công!\nBạn có muốn mở file ngay không?", "Mở file", JOptionPane.YES_NO_OPTION);
                if (open == JOptionPane.YES_OPTION && Desktop.isDesktopSupported()) {
                    Desktop.getDesktop().open(fileToSave);
                }
                
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Lỗi khi lưu file: " + ex.getMessage());
                ex.printStackTrace();
            }
        }
    }


    // Hiển thị lịch làm việc chi tiết khi chọn một nhân viên trong bảng lương
    private void upload() {
        int sr = tableES.getSelectedRow();
        List<DayStatus> x = new ArrayList<>();
        if(sr != -1){
            int id = Integer.parseInt(tableES.getValueAt(sr, 0).toString());
            for (ESalary e : esList) {
                if (e.getId() == id) {
                    x = e.getWorkDays();
                }
            }
        }
        
        // Xác định tháng/năm để vẽ lịch
        int month = LocalDate.now().getMonthValue();
        int year = LocalDate.now().getYear();
        
        try {
            String mStr = (String) cmbSalaryMonth.getSelectedItem();
            String yStr = (String) cmbSalaryYear.getSelectedItem();
            if (!"Tất cả".equals(mStr)) month = Integer.parseInt(mStr);
            if (!"Tất cả".equals(yStr)) year = Integer.parseInt(yStr);
        } catch (Exception e) {}

        drawAdminCalendar(month, year, x);
    }
    
    // Vẽ lịch làm việc cho Admin xem (tương tự như bên Employee nhưng chỉ xem)
    private void drawAdminCalendar(int month, int year, List<DayStatus> workDays) {
        pnlAdminCalendar.removeAll();
        
        // Chuyển List sang Map để tra cứu nhanh
        Map<LocalDate, String> statusMap = new HashMap<>();
        for (DayStatus ds : workDays) {
            statusMap.put(ds.getDate(), ds.getStatus());
        }

        YearMonth yearMonth = YearMonth.of(year, month);
        int daysInMonth = yearMonth.lengthOfMonth();
        
        // Vẽ tiêu đề tháng
        String monthName = yearMonth.getMonth().getDisplayName(TextStyle.FULL, new Locale("vi"));
        JLabel monthLabel = new JLabel("Lịch làm việc: " + monthName + " " + year);
        monthLabel.setBounds(10, 10, 300, 30);
        monthLabel.setFont(new java.awt.Font("Segoe UI", 1, 16));
        pnlAdminCalendar.add(monthLabel);

        int startX = 10;
        int startY = 50;
        int cellWidth = 50;
        int cellHeight = 50;
        int spacing = 5;
        
        int column = 0;
        for (int day = 1; day <= daysInMonth; day++) {
            LocalDate date = LocalDate.of(year, month, day);
            DayOfWeek dayOfWeek = date.getDayOfWeek();
            
            if (day == 1) {
                column = dayOfWeek.getValue() - 1; 
            }
            
            int x = startX + (column * (cellWidth + spacing));
            int y = startY;
            
            JPanel dayPanel = new JPanel();
            dayPanel.setLayout(null);
            dayPanel.setBounds(x, y, cellWidth, cellHeight);
            dayPanel.setBorder(new LineBorder(Color.BLACK));
            
            JLabel dayLabel = new JLabel(String.valueOf(day));
            dayLabel.setBounds(5, 5, 40, 20);
            
            String status = statusMap.get(date);
            if (status != null) {
                switch (status) {
                    case "WORKING":
                    case "ON_TIME":
                        dayPanel.setBackground(new Color(144, 238, 144)); // Xanh lá
                        break;
                    case "LATE":
                        dayPanel.setBackground(new Color(255, 255, 150)); // Vàng
                        break;
                    case "ABSENT":
                        dayPanel.setBackground(new Color(255, 182, 193)); // Đỏ/Hồng
                        break;
                    default:
                        dayPanel.setBackground(Color.WHITE);
                }
            } else {
                dayPanel.setBackground(Color.WHITE);
            }
            
            dayPanel.add(dayLabel);
            pnlAdminCalendar.add(dayPanel);
            
            column++;
            if (column > 6) {
                column = 0;
                startY += cellHeight + spacing;
            }
        }
        
        pnlAdminCalendar.revalidate();
        pnlAdminCalendar.repaint();
    }
    
    // Cập nhật bảng lương tổng hợp (tính toán số ngày công và lương)
    private void updateSETable(List<ESalary> x) {
        SEModel = (DefaultTableModel) tableES.getModel();
        SEModel.setRowCount(0);
        // Cập nhật tiêu đề cột để hiển thị bảng lương chi tiết
        SEModel.setColumnIdentifiers(new Object[] {"ID", "Họ Tên", "Đi làm", "Đi trễ", "Nghỉ", "Tổng lương"});
        
        for (ESalary e : x) {
            int working = 0;
            int late = 0;
            int absent = 0;
            
            for (DayStatus ds : e.getWorkDays()) {
                String status = ds.getStatus();
                if ("WORKING".equals(status) || "ON_TIME".equals(status)) {
                    working++;
                } else if ("LATE".equals(status)) {
                    late++;
                } else if ("ABSENT".equals(status)) {
                    absent++;
                }
            }
            
            // Tính lương: 180k/ngày (bao gồm đi làm và đi trễ)
            double totalSalary = (working + late) * 180000.0;
            
            String[] dataRow = {
                String.valueOf(e.getId()), 
                e.getName(),
                String.valueOf(working),
                String.valueOf(late),
                String.valueOf(absent),
                String.format("%,.0f VNĐ", totalSalary)
            };
            SEModel.addRow(dataRow);
        }
        
        // Thiết lập màu sắc cho các cột trong bảng
        tableES.setDefaultRenderer(Object.class, new javax.swing.table.DefaultTableCellRenderer() {
            @Override
            public java.awt.Component getTableCellRendererComponent(javax.swing.JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                java.awt.Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                if (!isSelected) {
                    c.setForeground(java.awt.Color.BLACK);
                    c.setFont(c.getFont().deriveFont(java.awt.Font.PLAIN));
                    
                    switch (column) {
                        case 2: // Đi làm
                            c.setForeground(new java.awt.Color(0, 153, 0)); // Xanh lá
                            break;
                        case 3: // Đi trễ
                            c.setForeground(new java.awt.Color(204, 153, 0)); // Vàng cam
                            break;
                        case 4: // Nghỉ
                            c.setForeground(java.awt.Color.RED); // Đỏ
                            break;
                        case 5: // Lương
                            c.setForeground(java.awt.Color.BLUE); // Xanh dương
                            c.setFont(c.getFont().deriveFont(java.awt.Font.BOLD));
                            break;
                    }
                }
                return c;
            }
        });
    }

    //EMPLOYEE====================================================================================================================
    private void initEmployeeList() {
        loadEmployees();
    }

    // Thêm nhân viên mới vào DB
    private void addEmployeeList() {
        try {
            // Tạo mã nhân viên tự động
            String employeeCode = txtMaNV.getText().trim();
            if (employeeCode.isEmpty()) {
                employeeCode = generateEmployeeCode();
                txtMaNV.setText(employeeCode);
            }
            
            // Parse dates
            Date dob = parseDate(birthDay.getSelectedItem() + "/" + birthMonth.getSelectedItem() + "/" + birthYear.getSelectedItem());
            String hireDateStr = cmbHireDay.getSelectedItem() + "/" + cmbHireMonth.getSelectedItem() + "/" + cmbHireYear.getSelectedItem();
            Date hireDateParsed = parseDate(hireDateStr);
            
            // Get department and position IDs
            int deptId = getDepartmentId(CbxDepartmentFromET.getSelectedItem().toString());
            int posId = getPositionId(txtPosition.getText());
            
            // Insert into database
            String query = "INSERT INTO employee (employee_code, full_name, date_of_birth, gender, " +
                          "hometown, phone_number, email, address, hire_date, salary, " +
                          "image_path, department_id, position_id) " +
                          "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
            
            try (PreparedStatement pstmt = conn.prepareStatement(query, Statement.RETURN_GENERATED_KEYS)) {
                pstmt.setString(1, employeeCode);
                pstmt.setString(2, txtHoTen.getText());
                pstmt.setDate(3, dob);
                pstmt.setString(4, rdoMale.isSelected() ? "Nam" : "Nữ");
                pstmt.setString(5, txtHomeTown.getText());
                pstmt.setString(6, txtPhoneNum.getText());
                pstmt.setString(7, txtEmail.getText());
                pstmt.setString(8, txtContactAddress.getText());
                pstmt.setDate(9, hireDateParsed);
                pstmt.setDouble(10, Double.parseDouble(salary.getText()));
                pstmt.setString(11, "ImgEmployee\\\\" + getFileName);
                pstmt.setInt(12, deptId);
                pstmt.setInt(13, posId);
                
                int rowsAffected = pstmt.executeUpdate();
                if (rowsAffected > 0) {
                    JOptionPane.showMessageDialog(null, "Thêm nhân viên thành công!");
                    loadEmployees();
                    clearEmployeeTextFields();
                }
            }
        } catch (SQLException ex) {
            Logger.getLogger(Admin.class.getName()).log(Level.SEVERE, null, ex);
            JOptionPane.showMessageDialog(null, "Lỗi thêm nhân viên: " + ex.getMessage());
        }
    }

    private void removeEmployeeFromTable() {
        int sr = tableEmployee.getSelectedRow();
        if (sr != -1) {
            int id = Integer.parseInt(tableEmployee.getValueAt(sr, 0).toString());
            
            int confirm = JOptionPane.showConfirmDialog(null, 
                "Bạn có chắc chắn muốn xóa nhân viên này?", 
                "Xác nhận xóa", 
                JOptionPane.YES_NO_OPTION);
            
            if (confirm == JOptionPane.YES_OPTION) {
                deleteEmployeeFromDatabase(id);
            }
        } else {
            JOptionPane.showMessageDialog(null, "Vui lòng chọn 1 đối tượng!");
        }
    }
    
    private void deleteEmployeeFromDatabase(int employeeId) {
        String query = "DELETE FROM employee WHERE id = ?";
        
        try (PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setInt(1, employeeId);
            
            int rowsAffected = pstmt.executeUpdate();
            if (rowsAffected > 0) {
                JOptionPane.showMessageDialog(null, "Đã xóa nhân viên thành công!");
                loadEmployees();
            }
        } catch (SQLException ex) {
            Logger.getLogger(Admin.class.getName()).log(Level.SEVERE, null, ex);
            JOptionPane.showMessageDialog(null, "Lỗi xóa nhân viên: " + ex.getMessage());
        }
    }

    private void writeEmployeeListToFile() {
        try {
            JOptionPane.showMessageDialog(null, "Dữ liệu đã được lưu trực tiếp vào database!");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(null, "Lưu không thành công!");
        }
    }

    private void updateEmployeeTable(List<Employee> x) {
        employeeModel = (DefaultTableModel) tableEmployee.getModel();
        employeeModel.setRowCount(0);
        for (Employee e : x) {
            String[] dataRow = {
                String.valueOf(e.getId()),
                e.getFullName(),
                e.getDateOfBirth(),
                e.getGender(),
                e.getHometown(),
                e.getPhoneNumber(),
                e.getEmail(),
                e.getAddress(),
                e.getHireDate(),
                String.valueOf(e.getSalary()),
                e.getDepartmentName(),
                e.getPositionName(),
                e.getImagePath()
            };
            employeeModel.addRow(dataRow);
        }
    }
    
    // Tìm kiếm nhân viên (kết hợp bộ lọc phòng ban)
    private void searchEmployee() {
        String searchText = txtFindEmployee.getText().trim().toLowerCase();
        String selectedDept = (cbxFilterDepartment != null) ? (String) cbxFilterDepartment.getSelectedItem() : "Tất cả phòng ban";
        boolean isAllDept = selectedDept == null || selectedDept.equals("Tất cả phòng ban");

        List<Employee> filteredList = new ArrayList<>();
        for (Employee e : employeesList) {
            boolean matchSearch = true;
            if (!searchText.isEmpty()) {
                matchSearch = e.getFullName().toLowerCase().contains(searchText) ||
                              e.getEmployeeCode().toLowerCase().contains(searchText) ||
                              e.getEmail().toLowerCase().contains(searchText);
            }
            
            boolean matchDept = true;
            if (!isAllDept) {
                matchDept = e.getDepartmentName().equals(selectedDept);
            }
            
            if (matchSearch && matchDept) {
                filteredList.add(e);
            }
        }
        updateEmployeeTable(filteredList);
    }

    public void insertCbxDay() {
        if (birthDay == null) {
            System.out.println("Error: birthDay is null in insertCbxDay()");
            return;
        }
        
        birthDay.removeAllItems();
        for (int i = 1; i <= 31; i++) {
            birthDay.addItem(String.format("%02d", i));
        }
        birthDay.setSelectedIndex(-1);
    }

    public void insertCbxMonth() {
        if (birthMonth == null) {
            System.out.println("Error: birthMonth is null in insertCbxMonth()");
            return;
        }
        
        birthMonth.removeAllItems();
        for (int i = 1; i <= 12; i++) {
            birthMonth.addItem(String.format("%02d", i));
        }
        birthMonth.setSelectedIndex(-1);
    }

    public void insertCbxYear() {
        if (birthYear == null) {
            System.out.println("Error: birthYear is null in insertCbxYear()");
            return;
        }
        
        birthYear.removeAllItems();
        for (int i = 1900; i <= Calendar.getInstance().get(Calendar.YEAR); i++) {
            birthYear.addItem(String.valueOf(i));
        }
        birthYear.setSelectedIndex(-1);
    }

    private void initHireDateComboboxes() {
        cmbHireDay.removeAllItems();
        for (int i = 1; i <= 31; i++) {
            cmbHireDay.addItem(String.format("%02d", i));
        }
        cmbHireMonth.removeAllItems();
        for (int i = 1; i <= 12; i++) {
            cmbHireMonth.addItem(String.format("%02d", i));
        }
        cmbHireYear.removeAllItems();
        int currentYear = Calendar.getInstance().get(Calendar.YEAR);
        for (int i = 2000; i <= currentYear; i++) {
            cmbHireYear.addItem(String.valueOf(i));
        }
    }

    private void insertCbxDepartmentFromEmployeeTable() {
        if (CbxDepartmentFromET == null) {
            System.out.println("Error: CbxDepartmentFromET is null");
            return;
        }
        
        CbxDepartmentFromET.removeAllItems();
        for (Department d : departmentList) {
            CbxDepartmentFromET.addItem(d.getDepartmentName());
        }
        CbxDepartmentFromET.setSelectedIndex(-1);
        
        updateFilterDepartmentCombobox();
    }
    
    private void updateFilterDepartmentCombobox() {
        if (cbxFilterDepartment == null) return;
        
        java.awt.event.ActionListener[] listeners = cbxFilterDepartment.getActionListeners();
        for (java.awt.event.ActionListener listener : listeners) {
            cbxFilterDepartment.removeActionListener(listener);
        }

        String currentSelection = (String) cbxFilterDepartment.getSelectedItem();
        
        cbxFilterDepartment.removeAllItems();
        cbxFilterDepartment.addItem("Tất cả phòng ban");
        
        for (Department d : departmentList) {
            cbxFilterDepartment.addItem(d.getDepartmentName());
        }
        
        if (currentSelection != null) {
            cbxFilterDepartment.setSelectedItem(currentSelection);
        } else {
            cbxFilterDepartment.setSelectedIndex(0);
        }

        for (java.awt.event.ActionListener listener : listeners) {
            cbxFilterDepartment.addActionListener(listener);
        }
    }
    
    private void insertCbxPositionFromEmployeeTable() {
        // Nếu có combobox cho position, thêm vào đây
    }

    private boolean checkDepartmentIsSelected() {
        return CbxDepartmentFromET != null && CbxDepartmentFromET.getSelectedIndex() != -1;
    }

    public boolean checkBirthdayIsSelected() {
        return birthDay != null && birthMonth != null && birthYear != null &&
               birthDay.getSelectedIndex() != -1 && 
               birthMonth.getSelectedIndex() != -1 && 
               birthYear.getSelectedIndex() != -1;
    }

    private void saveImage(File imageFile) throws IOException {
        try {
            String folderPath = "ImgEmployee";
            Path folder = Paths.get(folderPath);
            if (!Files.exists(folder)) {
                Files.createDirectories(folder);
            }
            Path des = Paths.get(folderPath, imageFile.getName());
            getFileName = imageFile.getName();
            int count = 0;
            String fileName;
            while (Files.exists(des)) {
                fileName = "img" + count + ".jpg";
                getFileName = fileName;
                des = Paths.get(folderPath, fileName);
                count++;
            }
            Files.copy(imageFile.toPath(), des);
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }

    private boolean isCheckEmpID(int empID) {
        String query = "SELECT COUNT(*) as count FROM employee WHERE employee_code = ?";
        
        try (PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setString(1, String.valueOf(empID));
            ResultSet rs = pstmt.executeQuery();
            
            if (rs.next()) {
                return rs.getInt("count") > 0;
            }
        } catch (SQLException ex) {
            Logger.getLogger(Admin.class.getName()).log(Level.SEVERE, null, ex);
        }
        return false;
    }
    
    private String generateEmployeeCode() {
        String query = "SELECT MAX(CAST(SUBSTRING(employee_code, 3) AS UNSIGNED)) as max_num FROM employee WHERE employee_code LIKE 'NV%'";
        
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            
            if (rs.next()) {
                int maxNum = rs.getInt("max_num");
                return "NV" + String.format("%03d", maxNum + 1);
            }
        } catch (SQLException ex) {
            Logger.getLogger(Admin.class.getName()).log(Level.SEVERE, null, ex);
        }
        return "NV001";
    }
    
    private int getDepartmentId(String departmentName) {
        String query = "SELECT id FROM department WHERE department_name = ?";
        
        try (PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setString(1, departmentName);
            ResultSet rs = pstmt.executeQuery();
            
            if (rs.next()) {
                return rs.getInt("id");
            }
        } catch (SQLException ex) {
            Logger.getLogger(Admin.class.getName()).log(Level.SEVERE, null, ex);
        }
        return 0;
    }
    
    private int getPositionId(String positionName) {
        String query = "SELECT id FROM positions WHERE position_name = ?";
        
        try (PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setString(1, positionName);
            ResultSet rs = pstmt.executeQuery();
            
            if (rs.next()) {
                return rs.getInt("id");
            }
        } catch (SQLException ex) {
            Logger.getLogger(Admin.class.getName()).log(Level.SEVERE, null, ex);
        }
        return 0;
    }

    //=============================================================================================================================
    //DEPARTMENT===================================================================================================================
    private void initDepartmentList() {
        // Khởi tạo danh sách phòng ban
        loadDepartments();
    }

    private void addDepartmentList() {
        try {
            String deptCode = txtDpmID.getText().trim();
            String deptName = txtDepartmentName.getText().trim();
            
            if (deptCode.isEmpty() || deptName.isEmpty()) {
                JOptionPane.showMessageDialog(null, "Vui lòng nhập đầy đủ thông tin!");
                return;
            }
            
            String query = "INSERT INTO department (department_code, department_name, address, phone_number, notes) " +
                          "VALUES (?, ?, ?, ?, ?)";
            
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setString(1, deptCode);
                pstmt.setString(2, deptName);
                pstmt.setString(3, txtDpmAddress.getText());
                pstmt.setString(4, txtDpmPhoneNumber.getText());
                pstmt.setString(5, txtDpmNote.getText());
                
                int rowsAffected = pstmt.executeUpdate();
                if (rowsAffected > 0) {
                    JOptionPane.showMessageDialog(null, "Thêm phòng ban thành công!");
                    loadDepartments();
                    clearDepartmentTextfields();
                    insertCbxDepartmentFromEmployeeTable();
                }
            }
        } catch (SQLException ex) {
            Logger.getLogger(Admin.class.getName()).log(Level.SEVERE, null, ex);
            JOptionPane.showMessageDialog(null, "Lỗi thêm phòng ban: " + ex.getMessage());
        }
    }

    private void removeDepartment() {
        int sr = tableDepartment.getSelectedRow();
        if (sr != -1) {
            int id = Integer.parseInt(tableDepartment.getValueAt(sr, 0).toString());
            
            int confirm = JOptionPane.showConfirmDialog(null, 
                "Bạn có chắc chắn muốn xóa phòng ban này?", 
                "Xác nhận xóa", 
                JOptionPane.YES_NO_OPTION);
            
            if (confirm == JOptionPane.YES_OPTION) {
                deleteDepartmentFromDatabase(id);
            }
        } else {
            JOptionPane.showMessageDialog(null, "Vui lòng chọn 1 đối tượng!");
        }
    }
    
    private void deleteDepartmentFromDatabase(int departmentId) {
        String query = "DELETE FROM department WHERE id = ?";
        
        try (PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setInt(1, departmentId);
            
            int rowsAffected = pstmt.executeUpdate();
            if (rowsAffected > 0) {
                JOptionPane.showMessageDialog(null, "Đã xoá phòng ban thành công!!");
                loadDepartments();
                insertCbxDepartmentFromEmployeeTable();
            }
        } catch (SQLException ex) {
            Logger.getLogger(Admin.class.getName()).log(Level.SEVERE, null, ex);
            JOptionPane.showMessageDialog(null, "Lỗi xóa phòng ban: " + ex.getMessage());
        }
    }

    private void updateDepartmentTable(List<Department> x) {
        departmentModel = (DefaultTableModel) tableDepartment.getModel();
        departmentModel.setRowCount(0);
        for (Department d : x) {
            // Đếm số nhân viên trong phòng
            int countEmployee = 0;
            String countQuery = "SELECT COUNT(*) as count FROM employee WHERE department_id = ?";
            
            try (PreparedStatement pstmt = conn.prepareStatement(countQuery)) {
                pstmt.setInt(1, d.getId());
                ResultSet rs = pstmt.executeQuery();
                if (rs.next()) {
                    countEmployee = rs.getInt("count");
                }
            } catch (SQLException ex) {
                Logger.getLogger(Admin.class.getName()).log(Level.SEVERE, null, ex);
            }

            String[] datarow = {
                String.valueOf(d.getId()),
                d.getDepartmentName(),
                d.getAddress(),
                d.getPhoneNumber(),
                String.valueOf(countEmployee),
                d.getNotes()
            };
            departmentModel.addRow(datarow);
        }
    }
    
    private void searchDepartment() {
        String searchText = txtFindDepartment.getText().trim().toLowerCase();
        if (searchText.isEmpty()) {
            updateDepartmentTable(departmentList);
        } else {
            List<Department> filteredList = new ArrayList<>();
            for (Department d : departmentList) {
                if (d.getDepartmentName().toLowerCase().contains(searchText) ||
                    d.getDepartmentCode().toLowerCase().contains(searchText)) {
                    filteredList.add(d);
                }
            }
            updateDepartmentTable(filteredList);
        }
    }

    private void writeDepartmentToFile() {
        JOptionPane.showMessageDialog(null, "Dữ liệu đã được lưu trực tiếp vào database!");
    }

    private boolean isCheckDepartID(int depID) {
        String query = "SELECT COUNT(*) as count FROM department WHERE department_code = ?";
        
        try (PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setString(1, String.valueOf(depID));
            ResultSet rs = pstmt.executeQuery();
            
            if (rs.next()) {
                return rs.getInt("count") > 0;
            }
        } catch (SQLException ex) {
            Logger.getLogger(Admin.class.getName()).log(Level.SEVERE, null, ex);
        }
        return false;
    }

    // ============================================================================================================================
    // PHAN QUYEN TAI KHOAN =======================================================================================================
    private void initAccountList() {
        loadAccounts();
    }

    private void writeAccountToFile() {
        JOptionPane.showMessageDialog(null, "Dữ liệu đã được lưu trực tiếp vào database!");
    }

    private void updateAccountTable(List<Account> accountList) {
        accountModel = (DefaultTableModel) tblAccountDivide.getModel();
        accountModel.setRowCount(0);
        for (Account acc : accountList) {
            String accountType = acc.getAccType() == 0 ? "Admin" : "Employee";
            String[] dataRow = {acc.getUsername(), acc.getPassword(), accountType};
            accountModel.addRow(dataRow);
        }
    }

    private void removeAccount() {
        int sr = tblAccountDivide.getSelectedRow();
        if (sr != -1) {
            String username = jTextField1.getText();
            
            int confirm = JOptionPane.showConfirmDialog(null, 
                "Bạn có chắc chắn muốn xóa tài khoản này?", 
                "Xác nhận xóa", 
                JOptionPane.YES_NO_OPTION);
            
            if (confirm == JOptionPane.YES_OPTION) {
                deleteAccountFromDatabase(username);
            }
        } else {
            JOptionPane.showMessageDialog(null, "Vui lòng chọn 1 đối tượng!!");
        }
    }
    
    private void deleteAccountFromDatabase(String username) {
        String query = "DELETE FROM account WHERE username = ?";
        
        try (PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setString(1, username);
            
            int rowsAffected = pstmt.executeUpdate();
            if (rowsAffected > 0) {
                JOptionPane.showMessageDialog(null, "Đã xoá tài khoản thành công!!");
                loadAccounts();
            }
        } catch (SQLException ex) {
            Logger.getLogger(Admin.class.getName()).log(Level.SEVERE, null, ex);
            JOptionPane.showMessageDialog(null, "Lỗi xóa tài khoản: " + ex.getMessage());
        }
    }

    // ============================================================================================================================
    // UTILITY METHODS ============================================================================================================
    
    private Date parseDate(String dateString) {
        if (dateString == null || dateString.isEmpty()) {
            return null;
        }
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
            java.util.Date date = sdf.parse(dateString);
            return new Date(date.getTime());
        } catch (ParseException e) {
            return null;
        }
    }
    
    private String formatDate(Date sqlDate) {
        if (sqlDate == null) {
            return "";
        }
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        return sdf.format(sqlDate);
    }
    private void btnAssignAccountActionPerformed(java.awt.event.ActionEvent evt) {
    int sr = tableEmployee.getSelectedRow();
    // Gán tài khoản cho nhân viên chưa có tài khoản
    if (sr != -1) {
        int employeeId = Integer.parseInt(tableEmployee.getValueAt(sr, 0).toString());
        String employeeName = tableEmployee.getValueAt(sr, 1).toString();
        
        // Hiển thị dialog chọn tài khoản
        String[] accountUsernames = getAvailableAccounts();
        if (accountUsernames.length == 0) {
            JOptionPane.showMessageDialog(this, "Không có tài khoản nào chưa được gán!");
            return;
        }
        
        String selectedUsername = (String) JOptionPane.showInputDialog(
            this,
            "Chọn tài khoản để gán cho nhân viên:\n" + employeeName,
            "Gán tài khoản",
            JOptionPane.PLAIN_MESSAGE,
            null,
            accountUsernames,
            accountUsernames[0]
        );
        
        if (selectedUsername != null && !selectedUsername.isEmpty()) {
            assignAccountToEmployee(employeeId, selectedUsername);
        }
    } else {
        JOptionPane.showMessageDialog(this, "Vui lòng chọn nhân viên!");
    }
}

private String[] getAvailableAccounts() {
    List<String> accounts = new ArrayList<>();
    String query = "SELECT username FROM account WHERE id NOT IN " +
                  "(SELECT account_id FROM employee WHERE account_id IS NOT NULL)";
    
    try (Statement stmt = conn.createStatement();
         ResultSet rs = stmt.executeQuery(query)) {
        
        while (rs.next()) {
            accounts.add(rs.getString("username"));
        }
    } catch (SQLException ex) {
        Logger.getLogger(Admin.class.getName()).log(Level.SEVERE, null, ex);
    }
    return accounts.toArray(new String[0]);
}

private void assignAccountToEmployee(int employeeId, String username) {
    String query = "UPDATE employee SET account_id = " +
                  "(SELECT id FROM account WHERE username = ?) " +
                  "WHERE id = ?";
    
    try (PreparedStatement pstmt = conn.prepareStatement(query)) {
        pstmt.setString(1, username);
        pstmt.setInt(2, employeeId);
        
        int rowsAffected = pstmt.executeUpdate();
        if (rowsAffected > 0) {
            JOptionPane.showMessageDialog(this, "Gán tài khoản thành công!");
            loadEmployees(); // Reload data
        }
    } catch (SQLException ex) {
        Logger.getLogger(Admin.class.getName()).log(Level.SEVERE, null, ex);
        JOptionPane.showMessageDialog(this, "Lỗi gán tài khoản: " + ex.getMessage());
    }
}
// Trong Admin.java, thêm phương thức để cập nhật mật khẩu
// Đổi mật khẩu cho tài khoản người dùng
private void btnChangePasswordActionPerformed(java.awt.event.ActionEvent evt) {
    int sr = tblAccountDivide.getSelectedRow();
    if (sr != -1) {
        String username = jTextField1.getText();
        
        // Hiển thị dialog nhập mật khẩu mới
        JPasswordField pf = new JPasswordField();
        int okCxl = JOptionPane.showConfirmDialog(this, pf, 
            "Nhập mật khẩu mới cho " + username, 
            JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        
        if (okCxl == JOptionPane.OK_OPTION) {
            String newPassword = new String(pf.getPassword());
            if (newPassword.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Mật khẩu không được để trống!");
                return;
            }
            
            updatePassword(username, newPassword);
        }
    } else {
        JOptionPane.showMessageDialog(this, "Vui lòng chọn tài khoản!");
    }
}

private void updatePassword(String username, String newPassword) {
    String query = "UPDATE account SET password = ? WHERE username = ?";
    
    try (PreparedStatement pstmt = conn.prepareStatement(query)) {
        pstmt.setString(1, newPassword);
        pstmt.setString(2, username);
        
        int rowsAffected = pstmt.executeUpdate();
        if (rowsAffected > 0) {
            JOptionPane.showMessageDialog(this, "Đã cập nhật mật khẩu thành công!");
            loadAccounts();
        }
    } catch (SQLException ex) {
        Logger.getLogger(Admin.class.getName()).log(Level.SEVERE, null, ex);
        JOptionPane.showMessageDialog(this, "Lỗi cập nhật mật khẩu: " + ex.getMessage());
    }
}
    // ... CÁC PHƯƠNG THỨC SỰ KIỆN VÀ GUI CODE GIỮ NGUYÊN ...
    // Chỉ cần thay đổi các phương thức gọi để sử dụng database

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {
        jPanel6 = new javax.swing.JPanel();
        jPanel1 = new javax.swing.JPanel();
        jLabel1 = new javax.swing.JLabel();
        btnQuitClicked = new javax.swing.JButton();
        jLabel2 = new javax.swing.JLabel();
        jTabbedPane1 = new javax.swing.JTabbedPane();
        jPanel2 = new javax.swing.JPanel();
        jPanel11 = new javax.swing.JPanel();
        txtFindEmployee = new javax.swing.JTextField();
        btnSearchEmp = new javax.swing.JButton();
        cbxFilterDepartment = new javax.swing.JComboBox<>();
        btnAddEmployee = new javax.swing.JButton();
        btnSaveEmployeeData = new javax.swing.JButton();
        jPanel12 = new javax.swing.JPanel();
        btnUpdateEmployee = new javax.swing.JButton();
        btnDeleteEmployee = new javax.swing.JButton();
        jScrollPane1 = new javax.swing.JScrollPane();
        tableEmployee = new javax.swing.JTable();
        jLabel3 = new javax.swing.JLabel();
        txtMaNV = new javax.swing.JTextField();
        jLabel4 = new javax.swing.JLabel();
        txtHoTen = new javax.swing.JTextField();
        jLabel5 = new javax.swing.JLabel();
        jLabel6 = new javax.swing.JLabel();
        rdoMale = new JRadioButton("Nam");
        rdoFemale = new JRadioButton("Nữ");
        bgGender = new ButtonGroup();
        bgGender.add(rdoMale);
        bgGender.add(rdoFemale);
        jLabel7 = new javax.swing.JLabel();
        txtEmail = new javax.swing.JTextField();
        jLabel8 = new javax.swing.JLabel();
        txtPhoneNum = new javax.swing.JTextField();
        jLabel9 = new javax.swing.JLabel();
        txtHomeTown = new javax.swing.JTextField();
        jLabel10 = new javax.swing.JLabel();
        txtContactAddress = new javax.swing.JTextField();
        cmbHireDay = new javax.swing.JComboBox<>();
        cmbHireMonth = new javax.swing.JComboBox<>();
        cmbHireYear = new javax.swing.JComboBox<>();
        jLabel11 = new javax.swing.JLabel();
        jLabel12 = new javax.swing.JLabel();
        salary = new javax.swing.JTextField();
        jLabel13 = new javax.swing.JLabel();
        btnUpload = new javax.swing.JButton();
        jPanel27 = new javax.swing.JPanel();
        labelImg = new javax.swing.JLabel();
        jLabel25 = new javax.swing.JLabel();
        jLabel26 = new javax.swing.JLabel();
        txtPosition = new javax.swing.JTextField();
        btnPrintEmpList = new javax.swing.JButton();
        btnStatistics = new javax.swing.JButton();
        jLabel28 = new javax.swing.JLabel();
        birthDay = new javax.swing.JComboBox<>();
        birthMonth = new javax.swing.JComboBox<>();
        birthYear = new javax.swing.JComboBox<>();
        CbxDepartmentFromET = new javax.swing.JComboBox<>();
        jPanel3 = new javax.swing.JPanel();
        jPanel13 = new javax.swing.JPanel();
        txtFindDepartment = new javax.swing.JTextField();
        btnSearchDpm = new javax.swing.JButton();
        btnAddDepartment = new javax.swing.JButton();
        btnSaveDepartmentData = new javax.swing.JButton();
        jPanel14 = new javax.swing.JPanel();
        btnUpdateDepartment = new javax.swing.JButton();
        btnDeleteDpm = new javax.swing.JButton();
        jScrollPane2 = new javax.swing.JScrollPane();
        tableDepartment = new javax.swing.JTable();
        jLabel15 = new javax.swing.JLabel();
        txtDpmID = new javax.swing.JTextField();
        jLabel17 = new javax.swing.JLabel();
        txtDepartmentName = new javax.swing.JTextField();
        jLabel18 = new javax.swing.JLabel();
        txtDpmPhoneNumber = new javax.swing.JTextField();
        jLabel19 = new javax.swing.JLabel();
        txtDpmAddress = new javax.swing.JTextField();
        jLabel20 = new javax.swing.JLabel();
        jScrollPane9 = new javax.swing.JScrollPane();
        txtDpmNote = new javax.swing.JTextArea();
        jLabel27 = new javax.swing.JLabel();
        btnPrintDpmList = new javax.swing.JButton();
        jPanel5 = new javax.swing.JPanel();
        pnlAdminCalendar = new javax.swing.JPanel();
        pnlAdminCalendar.setBackground(new java.awt.Color(255, 255, 255));
        pnlAdminCalendar.setLayout(null);
        
        // Thêm panel bộ lọc lương
        javax.swing.JPanel pnlFilterSalary = new javax.swing.JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT));
        pnlFilterSalary.add(new javax.swing.JLabel("Tháng:"));
        cmbSalaryMonth = new javax.swing.JComboBox<>();
        cmbSalaryMonth.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Tất cả", "01", "02", "03", "04", "05", "06", "07", "08", "09", "10", "11", "12" }));
        pnlFilterSalary.add(cmbSalaryMonth);
        
        pnlFilterSalary.add(new javax.swing.JLabel("Năm:"));
        cmbSalaryYear = new javax.swing.JComboBox<>();
        cmbSalaryYear.addItem("Tất cả");
        int currentYear = java.time.LocalDate.now().getYear();
        for(int i = 2020; i <= currentYear; i++) {
            cmbSalaryYear.addItem(String.valueOf(i));
        }
        pnlFilterSalary.add(cmbSalaryYear);
        
        // Set mặc định là tháng hiện tại
        cmbSalaryMonth.setSelectedItem(String.format("%02d", java.time.LocalDate.now().getMonthValue()));
        cmbSalaryYear.setSelectedItem(String.valueOf(currentYear));
        
        btnFilterSalary = new javax.swing.JButton("Xem");
        btnFilterSalary.addActionListener(evt -> filterSalary());
        pnlFilterSalary.add(btnFilterSalary);
        
        btnExportSalary = new javax.swing.JButton("Xuất Excel");
        btnExportSalary.addActionListener(evt -> exportSalaryToExcel());
        pnlFilterSalary.add(btnExportSalary);
        
        jScrollPane4 = new javax.swing.JScrollPane();
        tableES = new javax.swing.JTable();
        jPanel7 = new javax.swing.JPanel();
        jPanel17 = new javax.swing.JPanel();
        jLabel52 = new javax.swing.JLabel();
        jLabel53 = new javax.swing.JLabel();
        jPanel18 = new javax.swing.JPanel();
        jLabel54 = new javax.swing.JLabel();
        jPanel8 = new javax.swing.JPanel();
        jPanel21 = new javax.swing.JPanel();
        jLabel14 = new javax.swing.JLabel();
        jPanel9 = new javax.swing.JPanel();
        jScrollPane6 = new javax.swing.JScrollPane();
        tblAccountDivide = new javax.swing.JTable();
        jPanel10 = new javax.swing.JPanel();
        jLabel22 = new javax.swing.JLabel();
        jLabel29 = new javax.swing.JLabel();
        jLabel30 = new javax.swing.JLabel();
        jComboBox2 = new javax.swing.JComboBox<>();
        btnAccout = new javax.swing.JButton();
        jTextField1 = new javax.swing.JTextField();
        btnDelAcc = new javax.swing.JButton();
        jPanel22 = new javax.swing.JPanel();
        jLabel31 = new javax.swing.JLabel();
        jLabel32 = new javax.swing.JLabel();
        jLabel33 = new javax.swing.JLabel();
        jLabel34 = new javax.swing.JLabel();
        jLabel35 = new javax.swing.JLabel();
        jLabel36 = new javax.swing.JLabel();
        jLabel37 = new javax.swing.JLabel();
        jLabel38 = new javax.swing.JLabel();
        jCheckBox1 = new javax.swing.JCheckBox();
        jCheckBox2 = new javax.swing.JCheckBox();
        jCheckBox3 = new javax.swing.JCheckBox();
        jCheckBox4 = new javax.swing.JCheckBox();
        jCheckBox5 = new javax.swing.JCheckBox();
        jCheckBox6 = new javax.swing.JCheckBox();
        jLabel41 = new javax.swing.JLabel();
        jLabel42 = new javax.swing.JLabel();
        jLabel39 = new javax.swing.JLabel();
        jLabel40 = new javax.swing.JLabel();
        jLabel43 = new javax.swing.JLabel();
        jCheckBox7 = new javax.swing.JCheckBox();
        jCheckBox8 = new javax.swing.JCheckBox();
        jCheckBox9 = new javax.swing.JCheckBox();
        jLabel44 = new javax.swing.JLabel();
        jLabel45 = new javax.swing.JLabel();
        jLabel46 = new javax.swing.JLabel();
        jCheckBox10 = new javax.swing.JCheckBox();
        jCheckBox11 = new javax.swing.JCheckBox();
        jCheckBox12 = new javax.swing.JCheckBox();
        jLabel47 = new javax.swing.JLabel();
        jLabel48 = new javax.swing.JLabel();
        jLabel49 = new javax.swing.JLabel();
        jLabel50 = new javax.swing.JLabel();
        jCheckBox13 = new javax.swing.JCheckBox();
        jCheckBox14 = new javax.swing.JCheckBox();
        jCheckBox15 = new javax.swing.JCheckBox();
        jLabel51 = new javax.swing.JLabel();
        jCheckBox16 = new javax.swing.JCheckBox();
        jLabel16 = new javax.swing.JLabel();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setTitle("Admin ");

        jPanel6.setBackground(new java.awt.Color(255, 204, 204));

        jPanel1.setBackground(new java.awt.Color(255, 153, 255));

        jLabel1.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel1.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel1.setText("QUẢN TRỊ");

        btnQuitClicked.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Resources/quit.png"))); // NOI18N
        btnQuitClicked.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        btnQuitClicked.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnQuitClickedActionPerformed(evt);
            }
        });

        jLabel2.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel2.setText("Thoát:");

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addComponent(jLabel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jLabel2, javax.swing.GroupLayout.PREFERRED_SIZE, 57, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(btnQuitClicked, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap())
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(btnQuitClicked, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(jLabel2, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );

        jTabbedPane1.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(255, 102, 204), 2, true));
        jTabbedPane1.setTabPlacement(javax.swing.JTabbedPane.LEFT);
        jTabbedPane1.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N

        jPanel11.setBackground(new java.awt.Color(255, 204, 255));
        jPanel11.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(255, 51, 153), 2, true));

        txtFindEmployee.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N

        btnSearchEmp.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Resources/search.png"))); // NOI18N
        btnSearchEmp.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        btnSearchEmp.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSearchEmpActionPerformed(evt);
            }
        });

        cbxFilterDepartment.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Tất cả phòng ban" }));
        cbxFilterDepartment.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                searchEmployee();
            }
        });

        btnAddEmployee.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        btnAddEmployee.setText("Thêm mới");
        btnAddEmployee.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnAddEmployeeActionPerformed(evt);
            }
        });

        btnSaveEmployeeData.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        btnSaveEmployeeData.setText("Lưu");
        btnSaveEmployeeData.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSaveEmployeeDataActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout jPanel11Layout = new javax.swing.GroupLayout(jPanel11);
        jPanel11.setLayout(jPanel11Layout);
        jPanel11Layout.setHorizontalGroup(
            jPanel11Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel11Layout.createSequentialGroup()
                .addGap(23, 23, 23)
                .addComponent(txtFindEmployee, javax.swing.GroupLayout.PREFERRED_SIZE, 357, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(btnSearchEmp)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(cbxFilterDepartment, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(btnSaveEmployeeData, javax.swing.GroupLayout.PREFERRED_SIZE, 99, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(btnAddEmployee, javax.swing.GroupLayout.PREFERRED_SIZE, 99, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(26, 26, 26))
        );
        jPanel11Layout.setVerticalGroup(
            jPanel11Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel11Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel11Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(btnSaveEmployeeData, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(jPanel11Layout.createSequentialGroup()
                        .addGroup(jPanel11Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                            .addComponent(btnSearchEmp, javax.swing.GroupLayout.PREFERRED_SIZE, 31, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(txtFindEmployee)
                            .addComponent(cbxFilterDepartment))
                        .addGap(0, 0, Short.MAX_VALUE))
                    .addComponent(btnAddEmployee, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );

        jPanel12.setBackground(new java.awt.Color(255, 204, 255));
        jPanel12.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(255, 102, 153), 2, true));
        jPanel12.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                // Nếu click 2 lần trở lên vào vùng trống
                if (evt.getClickCount() >= 2) {
                    clearEmployeeTextFields();
                    tableEmployee.clearSelection(); // Bỏ chọn dòng trong bảng (chuyển về chế độ thêm mới)
                }
            }
        });

        btnUpdateEmployee.setText("Cập nhật");
        btnUpdateEmployee.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnUpdateEmployeeActionPerformed(evt);
            }
        });

        btnDeleteEmployee.setText("Xóa");
        btnDeleteEmployee.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnDeleteEmployeeActionPerformed(evt);
            }
        });

        tableEmployee.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        tableEmployee.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null, null, null, null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null, null, null, null, null, null, null}
            },
            new String [] {
                "Mã nhân viên", "Họ tên", "Ngày sinh", "Giới tính", "Quê quán", "Số ĐT", "Email", "ĐC liên hệ", "Ngày làm việc", "Lương", "Phòng ban", "Chức vụ", "Ảnh"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false, false, false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tableEmployee.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                tableEmployeeMouseClicked(evt);
            }
        });
        jScrollPane1.setViewportView(tableEmployee);

        jLabel3.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        jLabel3.setText("Mã nhân viên:");

        txtMaNV.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N

        jLabel4.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        jLabel4.setText("Họ tên:");

        txtHoTen.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N

        jLabel5.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        jLabel5.setText("Ngày sinh:");

        jLabel6.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        jLabel6.setText("Giới tính:");

        jLabel7.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        jLabel7.setText("Email:");

        txtEmail.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N

        jLabel8.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        jLabel8.setText("Số ĐT:");

        txtPhoneNum.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtPhoneNum.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyTyped(java.awt.event.KeyEvent evt) {
                txtPhoneNumKeyTyped(evt);
            }
        });

        jLabel9.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        jLabel9.setText("Quê quán:");

        txtHomeTown.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N

        jLabel10.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        jLabel10.setText("ĐC liên hệ:");

        txtContactAddress.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N

        jLabel11.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        jLabel11.setText("Ngày làm việc:");

        jLabel12.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        jLabel12.setText("Lương:");

        salary.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N

        jLabel13.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        jLabel13.setText("Ảnh:");

        btnUpload.setText("Upload...");
        btnUpload.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnUploadActionPerformed(evt);
            }
        });

        jPanel27.setBackground(new java.awt.Color(204, 204, 204));
        jPanel27.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(0, 204, 0), 2, true));

        labelImg.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);

        javax.swing.GroupLayout jPanel27Layout = new javax.swing.GroupLayout(jPanel27);
        jPanel27.setLayout(jPanel27Layout);
        jPanel27Layout.setHorizontalGroup(
            jPanel27Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(labelImg, javax.swing.GroupLayout.DEFAULT_SIZE, 121, Short.MAX_VALUE)
        );
        jPanel27Layout.setVerticalGroup(
            jPanel27Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(labelImg, javax.swing.GroupLayout.DEFAULT_SIZE, 121, Short.MAX_VALUE)
        );

        jLabel25.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        jLabel25.setText("Phòng ban:");

        jLabel26.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        jLabel26.setText("Chức vụ:");

        txtPosition.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N

        btnPrintEmpList.setText("Xuất File");
        btnPrintEmpList.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnPrintEmpListActionPerformed(evt);
            }
        });

        btnStatistics.setText("Thống kê");
        btnStatistics.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnStatisticsActionPerformed(evt);
            }
        });

        jLabel28.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel28.setText("Danh sách nhân viên:");

        javax.swing.GroupLayout jPanel12Layout = new javax.swing.GroupLayout(jPanel12);
        JButton btnAssignAccount = new javax.swing.JButton();
        btnAssignAccount.setText("Gán tài khoản");
        btnAssignAccount.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnAssignAccountActionPerformed(evt);
            }
        });
        jPanel12.setLayout(jPanel12Layout);
        jPanel12Layout.setHorizontalGroup(
            jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel12Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel12Layout.createSequentialGroup()
                        .addComponent(jScrollPane1)
                        .addContainerGap())
                    .addGroup(jPanel12Layout.createSequentialGroup()
                        .addGroup(jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(jPanel12Layout.createSequentialGroup()
                                .addGroup(jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addGroup(jPanel12Layout.createSequentialGroup()
                                        .addGroup(jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING, false)
                                            .addComponent(jLabel7, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                            .addComponent(jLabel3, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                            .addComponent(jLabel9, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addGroup(jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                                            .addGroup(jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                                .addComponent(txtEmail, javax.swing.GroupLayout.DEFAULT_SIZE, 211, Short.MAX_VALUE)
                                                .addComponent(txtMaNV))
                                            .addComponent(txtHomeTown, javax.swing.GroupLayout.PREFERRED_SIZE, 234, javax.swing.GroupLayout.PREFERRED_SIZE)))
                                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel12Layout.createSequentialGroup()
                                        .addGroup(jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel12Layout.createSequentialGroup()
                                                .addComponent(jLabel11)
                                                .addGap(3, 3, 3))
                                            .addGroup(jPanel12Layout.createSequentialGroup()
                                                .addComponent(jLabel25)
                                                .addGap(23, 23, 23)))
                                        .addGroup(jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                            .addGroup(jPanel12Layout.createSequentialGroup()
                                                .addGap(6, 6, 6)
                                                .addComponent(CbxDepartmentFromET, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                                            .addGroup(jPanel12Layout.createSequentialGroup()
                                                .addComponent(cmbHireDay, javax.swing.GroupLayout.PREFERRED_SIZE, 52, javax.swing.GroupLayout.PREFERRED_SIZE)
                                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                                .addComponent(cmbHireMonth, javax.swing.GroupLayout.PREFERRED_SIZE, 47, javax.swing.GroupLayout.PREFERRED_SIZE)
                                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                                .addComponent(cmbHireYear, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))))
                                .addGap(18, 18, 18)
                                .addGroup(jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addGroup(jPanel12Layout.createSequentialGroup()
                                        .addGroup(jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                            .addGroup(jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                                                .addComponent(jLabel4, javax.swing.GroupLayout.PREFERRED_SIZE, 68, javax.swing.GroupLayout.PREFERRED_SIZE)
                                                .addGroup(jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                                    .addComponent(jLabel10)
                                                    .addComponent(jLabel6, javax.swing.GroupLayout.PREFERRED_SIZE, 68, javax.swing.GroupLayout.PREFERRED_SIZE)))
                                            .addComponent(jLabel12, javax.swing.GroupLayout.PREFERRED_SIZE, 68, javax.swing.GroupLayout.PREFERRED_SIZE))
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                        .addGroup(jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                            .addGroup(jPanel12Layout.createSequentialGroup()
                                                .addComponent(rdoMale)
                                                .addGap(18, 18, 18)
                                                .addComponent(rdoFemale))
                                            .addComponent(txtHoTen)
                                            .addComponent(txtContactAddress)
                                            .addComponent(salary)))
                                    .addGroup(jPanel12Layout.createSequentialGroup()
                                        .addComponent(jLabel26, javax.swing.GroupLayout.PREFERRED_SIZE, 68, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(txtPosition)))
                                .addGap(18, 18, 18)
                                .addGroup(jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                    .addComponent(jLabel8, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                    .addComponent(jLabel13, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                    .addComponent(jLabel5, javax.swing.GroupLayout.DEFAULT_SIZE, 76, Short.MAX_VALUE)))
                            .addGroup(jPanel12Layout.createSequentialGroup()
                                .addComponent(jLabel28)
                                .addGap(0, 0, Short.MAX_VALUE)))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(txtPhoneNum, javax.swing.GroupLayout.PREFERRED_SIZE, 179, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addGroup(jPanel12Layout.createSequentialGroup()
                                .addComponent(btnUpload)
                                .addGap(27, 27, 27)
                                .addComponent(jPanel27, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addGroup(jPanel12Layout.createSequentialGroup()
                                .addComponent(birthDay, javax.swing.GroupLayout.PREFERRED_SIZE, 52, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                .addComponent(birthMonth, javax.swing.GroupLayout.PREFERRED_SIZE, 47, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(birthYear, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                        .addGap(88, 88, 88))
                    .addGroup(jPanel12Layout.createSequentialGroup()
                        .addComponent(btnUpdateEmployee, javax.swing.GroupLayout.PREFERRED_SIZE, 103, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnDeleteEmployee, javax.swing.GroupLayout.PREFERRED_SIZE, 103, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnPrintEmpList, javax.swing.GroupLayout.PREFERRED_SIZE, 110, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnStatistics, javax.swing.GroupLayout.PREFERRED_SIZE, 100, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))))
        );
        jPanel12Layout.setVerticalGroup(
            jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel12Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(jLabel3)
                        .addComponent(jLabel4)
                        .addComponent(txtMaNV, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(txtHoTen, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addComponent(jLabel5, javax.swing.GroupLayout.PREFERRED_SIZE, 24, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(birthDay, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(birthMonth, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(birthYear, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(jLabel8, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(txtPhoneNum, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(jLabel6)
                        .addComponent(rdoMale)
                        .addComponent(rdoFemale)
                        .addComponent(jLabel9)
                        .addComponent(txtHomeTown, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel12Layout.createSequentialGroup()
                        .addGroup(jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                            .addGroup(jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                .addComponent(txtEmail)
                                .addComponent(jLabel10)
                                .addComponent(txtContactAddress, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addComponent(jLabel13)
                                .addComponent(btnUpload))
                            .addComponent(jLabel7, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addGroup(jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabel11)
                            .addComponent(cmbHireDay, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(cmbHireMonth, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(cmbHireYear, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jLabel12)
                            .addComponent(salary, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addGroup(jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                .addComponent(jLabel26)
                                .addComponent(txtPosition, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addGroup(jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                .addComponent(jLabel25)
                                .addComponent(CbxDepartmentFromET, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                        .addGap(18, 18, 18)
                        .addComponent(jLabel28))
                    .addComponent(jPanel27, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 239, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addComponent(btnUpdateEmployee, javax.swing.GroupLayout.DEFAULT_SIZE, 35, Short.MAX_VALUE)
                    .addComponent(btnDeleteEmployee, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(btnPrintEmpList, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(btnStatistics, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );

        javax.swing.GroupLayout jPanel2Layout = new javax.swing.GroupLayout(jPanel2);
        jPanel2.setLayout(jPanel2Layout);
        jPanel2Layout.setHorizontalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jPanel11, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(jPanel12, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );
        jPanel2Layout.setVerticalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jPanel11, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jPanel12, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addContainerGap())
        );

        jTabbedPane1.addTab("Quản lý nhân viên", jPanel2);

        jPanel13.setBackground(new java.awt.Color(255, 204, 255));
        jPanel13.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(255, 51, 153), 2, true));

        btnSearchDpm.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Resources/search.png"))); // NOI18N
        btnSearchDpm.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        btnSearchDpm.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSearchDpmActionPerformed(evt);
            }
        });

        btnAddDepartment.setText("Thêm mới");
        btnAddDepartment.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnAddDepartmentActionPerformed(evt);
            }
        });

        btnSaveDepartmentData.setText("Lưu");
        btnSaveDepartmentData.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSaveDepartmentDataActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout jPanel13Layout = new javax.swing.GroupLayout(jPanel13);
        jPanel13.setLayout(jPanel13Layout);
        jPanel13Layout.setHorizontalGroup(
            jPanel13Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel13Layout.createSequentialGroup()
                .addGap(23, 23, 23)
                .addComponent(txtFindDepartment, javax.swing.GroupLayout.PREFERRED_SIZE, 357, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(btnSearchDpm)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(btnSaveDepartmentData, javax.swing.GroupLayout.PREFERRED_SIZE, 103, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(btnAddDepartment, javax.swing.GroupLayout.PREFERRED_SIZE, 120, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(26, 26, 26))
        );
        jPanel13Layout.setVerticalGroup(
            jPanel13Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel13Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel13Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(btnAddDepartment, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(btnSaveDepartmentData, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(jPanel13Layout.createSequentialGroup()
                        .addGroup(jPanel13Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING, false)
                            .addComponent(btnSearchDpm, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.PREFERRED_SIZE, 0, Short.MAX_VALUE)
                            .addComponent(txtFindDepartment, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.DEFAULT_SIZE, 31, Short.MAX_VALUE))
                        .addGap(0, 0, Short.MAX_VALUE)))
                .addContainerGap())
        );

        jPanel14.setBackground(new java.awt.Color(255, 204, 255));
        jPanel14.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(255, 102, 153), 2, true));
        jPanel14.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                if (evt.getClickCount() >= 2) {
                    clearDepartmentTextfields();
                    tableDepartment.clearSelection();
                    txtDpmID.setEditable(true);
                }
            }
        });

        btnUpdateDepartment.setText("Cập nhật");
        btnUpdateDepartment.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnUpdateDepartmentActionPerformed(evt);
            }
        });

        btnDeleteDpm.setText("Xóa");
        btnDeleteDpm.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnDeleteDpmActionPerformed(evt);
            }
        });

        tableDepartment.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null, null, null},
                {null, null, null, null, null, null},
                {null, null, null, null, null, null},
                {null, null, null, null, null, null}
            },
            new String [] {
                "Số phòng", "Tên phòng", "Địa chỉ", "Số điện thoại", "SL nhân viên", "Ghi chú"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tableDepartment.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                tableDepartmentMouseClicked(evt);
            }
        });
        jScrollPane2.setViewportView(tableDepartment);

        jLabel15.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        jLabel15.setText("ID Phòng:");

        txtDpmID.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N

        jLabel17.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        jLabel17.setText("Tên phòng:");

        txtDepartmentName.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N

        jLabel18.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        jLabel18.setText("Số điện thoại:");

        txtDpmPhoneNumber.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtDpmPhoneNumber.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyTyped(java.awt.event.KeyEvent evt) {
                txtDpmPhoneNumberKeyTyped(evt);
            }
        });

        jLabel19.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        jLabel19.setText("Địa chỉ:");

        txtDpmAddress.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N

        jLabel20.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        jLabel20.setText("Ghi chú:");

        txtDpmNote.setColumns(20);
        txtDpmNote.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtDpmNote.setRows(5);
        jScrollPane9.setViewportView(txtDpmNote);

        jLabel27.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel27.setText("Danh sách các phòng:");

        btnPrintDpmList.setText("Xuất File");
        btnPrintDpmList.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnPrintDpmListActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout jPanel14Layout = new javax.swing.GroupLayout(jPanel14);
        jPanel14.setLayout(jPanel14Layout);
        jPanel14Layout.setHorizontalGroup(
            jPanel14Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel14Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel14Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jScrollPane2, javax.swing.GroupLayout.DEFAULT_SIZE, 1051, Short.MAX_VALUE)
                    .addGroup(jPanel14Layout.createSequentialGroup()
                        .addGroup(jPanel14Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(jPanel14Layout.createSequentialGroup()
                                .addComponent(btnUpdateDepartment, javax.swing.GroupLayout.PREFERRED_SIZE, 103, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(btnDeleteDpm, javax.swing.GroupLayout.PREFERRED_SIZE, 103, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(btnPrintDpmList, javax.swing.GroupLayout.PREFERRED_SIZE, 110, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addGroup(jPanel14Layout.createSequentialGroup()
                                .addGroup(jPanel14Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(jLabel18)
                                    .addComponent(jLabel15))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(jPanel14Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(txtDpmID, javax.swing.GroupLayout.PREFERRED_SIZE, 144, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(txtDpmPhoneNumber, javax.swing.GroupLayout.PREFERRED_SIZE, 170, javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addGap(21, 21, 21)
                                .addGroup(jPanel14Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(jLabel20)
                                    .addComponent(jLabel17))
                                .addGap(21, 21, 21)
                                .addGroup(jPanel14Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addGroup(jPanel14Layout.createSequentialGroup()
                                        .addComponent(txtDepartmentName, javax.swing.GroupLayout.PREFERRED_SIZE, 170, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addGap(104, 104, 104)
                                        .addComponent(jLabel19)
                                        .addGap(18, 18, 18)
                                        .addComponent(txtDpmAddress, javax.swing.GroupLayout.PREFERRED_SIZE, 267, javax.swing.GroupLayout.PREFERRED_SIZE))
                                    .addComponent(jScrollPane9, javax.swing.GroupLayout.PREFERRED_SIZE, 253, javax.swing.GroupLayout.PREFERRED_SIZE)))
                            .addComponent(jLabel27, javax.swing.GroupLayout.PREFERRED_SIZE, 153, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addGap(0, 0, Short.MAX_VALUE)))
                .addContainerGap())
        );
        jPanel14Layout.setVerticalGroup(
            jPanel14Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel14Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel14Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel14Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(jLabel17)
                        .addComponent(txtDepartmentName, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(jLabel19)
                        .addComponent(txtDpmAddress, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(jPanel14Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(jLabel15)
                        .addComponent(txtDpmID, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(jPanel14Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel14Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(jLabel18)
                        .addComponent(txtDpmPhoneNumber, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(jLabel20))
                    .addComponent(jScrollPane9, javax.swing.GroupLayout.PREFERRED_SIZE, 49, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 100, Short.MAX_VALUE)
                .addComponent(jLabel27)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, 267, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel14Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addComponent(btnPrintDpmList, javax.swing.GroupLayout.DEFAULT_SIZE, 35, Short.MAX_VALUE)
                    .addComponent(btnUpdateDepartment, javax.swing.GroupLayout.DEFAULT_SIZE, 35, Short.MAX_VALUE)
                    .addComponent(btnDeleteDpm, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );

        javax.swing.GroupLayout jPanel3Layout = new javax.swing.GroupLayout(jPanel3);
        jPanel3.setLayout(jPanel3Layout);
        jPanel3Layout.setHorizontalGroup(
            jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel3Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jPanel14, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(jPanel13, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );
        jPanel3Layout.setVerticalGroup(
            jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel3Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jPanel13, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jPanel14, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addContainerGap())
        );

        jTabbedPane1.addTab("Quản lý phòng ban", jPanel3);

        tableES.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null},
                {null, null},
                {null, null},
                {null, null}
            },
            new String [] {
                "ID", "Họ Tên"
            }
        ));
        jScrollPane4.setViewportView(tableES);

        jPanel7.setBackground(new java.awt.Color(255, 0, 0));
        jPanel7.setPreferredSize(new java.awt.Dimension(30, 30));

        javax.swing.GroupLayout jPanel7Layout = new javax.swing.GroupLayout(jPanel7);
        jPanel7.setLayout(jPanel7Layout);
        jPanel7Layout.setHorizontalGroup(
            jPanel7Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 30, Short.MAX_VALUE)
        );
        jPanel7Layout.setVerticalGroup(
            jPanel7Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 30, Short.MAX_VALUE)
        );

        jPanel17.setBackground(new java.awt.Color(0, 255, 0));
        jPanel17.setPreferredSize(new java.awt.Dimension(30, 30));

        javax.swing.GroupLayout jPanel17Layout = new javax.swing.GroupLayout(jPanel17);
        jPanel17.setLayout(jPanel17Layout);
        jPanel17Layout.setHorizontalGroup(
            jPanel17Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 30, Short.MAX_VALUE)
        );
        jPanel17Layout.setVerticalGroup(
            jPanel17Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 30, Short.MAX_VALUE)
        );

        jLabel52.setText("Nghỉ");

        jLabel53.setText("Đi làm đúng giờ");

        jPanel18.setBackground(new java.awt.Color(255, 255, 0));
        jPanel18.setPreferredSize(new java.awt.Dimension(30, 30));

        javax.swing.GroupLayout jPanel18Layout = new javax.swing.GroupLayout(jPanel18);
        jPanel18.setLayout(jPanel18Layout);
        jPanel18Layout.setHorizontalGroup(
            jPanel18Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 30, Short.MAX_VALUE)
        );
        jPanel18Layout.setVerticalGroup(
            jPanel18Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 30, Short.MAX_VALUE)
        );

        jLabel54.setText("Đi làm trễ");

        javax.swing.GroupLayout jPanel5Layout = new javax.swing.GroupLayout(jPanel5);
        jPanel5.setLayout(jPanel5Layout);
        jPanel5Layout.setHorizontalGroup(
            jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel5Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(pnlFilterSalary, javax.swing.GroupLayout.DEFAULT_SIZE, 465, Short.MAX_VALUE)
                    .addComponent(jScrollPane4, javax.swing.GroupLayout.DEFAULT_SIZE, 465, Short.MAX_VALUE))
                .addGroup(jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel5Layout.createSequentialGroup()
                        .addGap(117, 117, 117)
                        .addComponent(jPanel7, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(jLabel52, javax.swing.GroupLayout.PREFERRED_SIZE, 52, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(49, 49, 49)
                        .addComponent(jPanel17, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(jLabel53)
                        .addGap(37, 37, 37)
                        .addComponent(jPanel18, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(jLabel54, javax.swing.GroupLayout.PREFERRED_SIZE, 66, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel5Layout.createSequentialGroup()
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(pnlAdminCalendar, javax.swing.GroupLayout.PREFERRED_SIZE, 599, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addContainerGap())
        );
        jPanel5Layout.setVerticalGroup(
            jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel5Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel5Layout.createSequentialGroup()
                        .addComponent(pnlAdminCalendar, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addGroup(jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(jPanel7, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jLabel52, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jPanel17, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jLabel53, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jPanel18, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jLabel54, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)))
                    .addGroup(jPanel5Layout.createSequentialGroup()
                        .addComponent(pnlFilterSalary, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jScrollPane4, javax.swing.GroupLayout.DEFAULT_SIZE, 550, Short.MAX_VALUE)))
                .addContainerGap())
        );

        jTabbedPane1.addTab("Lương, chấm công", jPanel5);

        jPanel21.setBackground(new java.awt.Color(255, 255, 255));
        jPanel21.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(204, 204, 204), 1, true));

        jLabel14.setText("TÀI KHOẢN VÀ PHÂN QUYỀN");

        javax.swing.GroupLayout jPanel21Layout = new javax.swing.GroupLayout(jPanel21);
        jPanel21.setLayout(jPanel21Layout);
        jPanel21Layout.setHorizontalGroup(
            jPanel21Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel21Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel14, javax.swing.GroupLayout.DEFAULT_SIZE, 1059, Short.MAX_VALUE))
        );
        jPanel21Layout.setVerticalGroup(
            jPanel21Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jLabel14, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, 21, Short.MAX_VALUE)
        );

        jPanel9.setBackground(new java.awt.Color(255, 255, 255));
        jPanel9.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(204, 204, 204), 1, true));

        tblAccountDivide.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null},
                {null, null, null},
                {null, null, null},
                {null, null, null}
            },
            new String [] {
                "Tài khoản", "Mật khẩu ", "Quyền "
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblAccountDivide.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                tblAccountDivideMouseClicked(evt);
            }
        });
        jScrollPane6.setViewportView(tblAccountDivide);

        jPanel10.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(204, 204, 204), 1, true));

        jLabel22.setText("Chi tiết tài khoản:");

        jLabel29.setText("Tên tài khoản:");

        jLabel30.setText("Sửa quyền");

        jComboBox2.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "admin", "employee", " " }));

        btnAccout.setText("Lưu");
        btnAccout.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnAccoutActionPerformed(evt);
            }
        });

        jTextField1.setEditable(false);
        jTextField1.setBackground(new java.awt.Color(204, 204, 204));

        btnDelAcc.setText("Xóa");
        btnDelAcc.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnDelAccActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout jPanel10Layout = new javax.swing.GroupLayout(jPanel10);
        jPanel10.setLayout(jPanel10Layout);
        jPanel10Layout.setHorizontalGroup(
            jPanel10Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel10Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel10Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING, false)
                    .addComponent(jLabel29, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(jLabel22, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(jLabel30, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.PREFERRED_SIZE, 91, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(51, 51, 51)
                .addGroup(jPanel10Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jTextField1, javax.swing.GroupLayout.DEFAULT_SIZE, 229, Short.MAX_VALUE)
                    .addGroup(jPanel10Layout.createSequentialGroup()
                        .addGroup(jPanel10Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(jPanel10Layout.createSequentialGroup()
                                .addComponent(btnAccout)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                .addComponent(btnDelAcc))
                            .addComponent(jComboBox2, javax.swing.GroupLayout.PREFERRED_SIZE, 160, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addGap(0, 0, Short.MAX_VALUE)))
                .addContainerGap())
        );
        jPanel10Layout.setVerticalGroup(
            jPanel10Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel10Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel22)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel10Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel29, javax.swing.GroupLayout.PREFERRED_SIZE, 24, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jTextField1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(jPanel10Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel30)
                    .addComponent(jComboBox2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(18, 18, 18)
                .addGroup(jPanel10Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnAccout)
                    .addComponent(btnDelAcc))
                .addContainerGap(14, Short.MAX_VALUE))
        );

        jLabel31.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel31.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel31.setText("Quản lý nhân viên");

        jLabel32.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel32.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel32.setText("Quản lý phòng ban");

        jLabel33.setText("Thêm nhân viên");

        jLabel34.setText("Sửa, xóa nhân viên");

        jLabel35.setText("Thêm phòng ban");

        jLabel36.setText("Sửa, xóa phòng ban");

        jLabel37.setText("Xuất Excel");

        jLabel38.setText("Xuất Excel");

        jLabel41.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel41.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel41.setText("Quản lý chức vụ");

        jLabel42.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel42.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel42.setText("Quản lý lịch làm việc");

        jLabel39.setText("Xuất Excel");

        jLabel40.setText("Sửa, xóa chức vụ");

        jLabel43.setText("Thêm chức vụ");

        jLabel44.setText("Xuất Excel");

        jLabel45.setText("Sửa, xóa lịch làm việc");

        jLabel46.setText("Thêm lịch làm việc");

        jLabel47.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel47.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel47.setText("Quản lý lương, chấm công");

        jLabel48.setText("Xem danh sách chấm công");

        jLabel49.setText("Sửa, xóa bảng chấm công");

        jLabel50.setText("Xuất Excel");

        jLabel51.setText("Chấm công nhân viên");

        javax.swing.GroupLayout jPanel22Layout = new javax.swing.GroupLayout(jPanel22);
        jPanel22.setLayout(jPanel22Layout);
        jPanel22Layout.setHorizontalGroup(
            jPanel22Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel22Layout.createSequentialGroup()
                .addGap(69, 69, 69)
                .addGroup(jPanel22Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jLabel41, javax.swing.GroupLayout.PREFERRED_SIZE, 103, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel31))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGroup(jPanel22Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel32, javax.swing.GroupLayout.PREFERRED_SIZE, 112, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel42))
                .addGap(97, 97, 97))
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel22Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel22Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addGroup(jPanel22Layout.createSequentialGroup()
                        .addGroup(jPanel22Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(jPanel22Layout.createSequentialGroup()
                                .addComponent(jLabel50)
                                .addGap(0, 0, Short.MAX_VALUE))
                            .addComponent(jLabel48, javax.swing.GroupLayout.DEFAULT_SIZE, 183, Short.MAX_VALUE)
                            .addComponent(jLabel49, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                            .addComponent(jLabel51, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                        .addGap(35, 35, 35)
                        .addGroup(jPanel22Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jCheckBox13, javax.swing.GroupLayout.PREFERRED_SIZE, 48, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jCheckBox14, javax.swing.GroupLayout.PREFERRED_SIZE, 48, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jCheckBox15, javax.swing.GroupLayout.PREFERRED_SIZE, 48, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jCheckBox16, javax.swing.GroupLayout.PREFERRED_SIZE, 48, javax.swing.GroupLayout.PREFERRED_SIZE)))
                    .addGroup(jPanel22Layout.createSequentialGroup()
                        .addGroup(jPanel22Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabel39)
                            .addComponent(jLabel43)
                            .addComponent(jLabel40))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addGroup(jPanel22Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jCheckBox7, javax.swing.GroupLayout.PREFERRED_SIZE, 48, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jCheckBox8, javax.swing.GroupLayout.PREFERRED_SIZE, 48, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jCheckBox9, javax.swing.GroupLayout.PREFERRED_SIZE, 48, javax.swing.GroupLayout.PREFERRED_SIZE)))
                    .addGroup(javax.swing.GroupLayout.Alignment.LEADING, jPanel22Layout.createSequentialGroup()
                        .addComponent(jLabel33)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(jCheckBox1, javax.swing.GroupLayout.PREFERRED_SIZE, 48, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(javax.swing.GroupLayout.Alignment.LEADING, jPanel22Layout.createSequentialGroup()
                        .addComponent(jLabel34)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(jCheckBox2, javax.swing.GroupLayout.PREFERRED_SIZE, 48, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(javax.swing.GroupLayout.Alignment.LEADING, jPanel22Layout.createSequentialGroup()
                        .addComponent(jLabel37)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(jCheckBox3, javax.swing.GroupLayout.PREFERRED_SIZE, 48, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(jPanel22Layout.createSequentialGroup()
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(jLabel47)
                        .addGap(57, 57, 57)))
                .addGap(12, 12, 12)
                .addGroup(jPanel22Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel22Layout.createSequentialGroup()
                        .addGroup(jPanel22Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(jPanel22Layout.createSequentialGroup()
                                .addGap(17, 17, 17)
                                .addComponent(jLabel35, javax.swing.GroupLayout.PREFERRED_SIZE, 107, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel22Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                .addComponent(jLabel38, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addComponent(jLabel36, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)))
                        .addGap(135, 135, 135)
                        .addGroup(jPanel22Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jCheckBox4, javax.swing.GroupLayout.PREFERRED_SIZE, 48, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jCheckBox5, javax.swing.GroupLayout.PREFERRED_SIZE, 48, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jCheckBox6, javax.swing.GroupLayout.PREFERRED_SIZE, 48, javax.swing.GroupLayout.PREFERRED_SIZE)))
                    .addGroup(jPanel22Layout.createSequentialGroup()
                        .addGap(17, 17, 17)
                        .addGroup(jPanel22Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(jPanel22Layout.createSequentialGroup()
                                .addGroup(jPanel22Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(jLabel44, javax.swing.GroupLayout.PREFERRED_SIZE, 124, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(jLabel45, javax.swing.GroupLayout.PREFERRED_SIZE, 148, javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addGap(98, 98, 98)
                                .addGroup(jPanel22Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(jCheckBox10, javax.swing.GroupLayout.PREFERRED_SIZE, 48, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(jCheckBox11, javax.swing.GroupLayout.PREFERRED_SIZE, 48, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(jCheckBox12, javax.swing.GroupLayout.PREFERRED_SIZE, 48, javax.swing.GroupLayout.PREFERRED_SIZE)))
                            .addComponent(jLabel46, javax.swing.GroupLayout.PREFERRED_SIZE, 124, javax.swing.GroupLayout.PREFERRED_SIZE))))
                .addGap(24, 24, 24))
        );
        jPanel22Layout.setVerticalGroup(
            jPanel22Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel22Layout.createSequentialGroup()
                .addGap(14, 14, 14)
                .addGroup(jPanel22Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jCheckBox3)
                    .addGroup(jPanel22Layout.createSequentialGroup()
                        .addGroup(jPanel22Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabel31, javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(jLabel32))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(jPanel22Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(jPanel22Layout.createSequentialGroup()
                                .addGroup(jPanel22Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                                    .addGroup(jPanel22Layout.createSequentialGroup()
                                        .addGroup(jPanel22Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                            .addComponent(jLabel33)
                                            .addComponent(jCheckBox1))
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                        .addGroup(jPanel22Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                            .addComponent(jLabel36, javax.swing.GroupLayout.Alignment.TRAILING)
                                            .addComponent(jLabel34)))
                                    .addComponent(jCheckBox2))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                .addGroup(jPanel22Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                    .addComponent(jLabel37)
                                    .addComponent(jLabel38)))
                            .addGroup(jPanel22Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                                .addComponent(jCheckBox6)
                                .addGroup(jPanel22Layout.createSequentialGroup()
                                    .addGroup(jPanel22Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                        .addComponent(jLabel35)
                                        .addGroup(jPanel22Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                                            .addGroup(jPanel22Layout.createSequentialGroup()
                                                .addComponent(jCheckBox4)
                                                .addGap(28, 28, 28))
                                            .addComponent(jCheckBox5)))
                                    .addGap(28, 28, 28))))))
                .addGap(79, 79, 79)
                .addGroup(jPanel22Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel41, javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jLabel42))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(jPanel22Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jCheckBox9)
                    .addGroup(jPanel22Layout.createSequentialGroup()
                        .addGroup(jPanel22Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addGroup(jPanel22Layout.createSequentialGroup()
                                .addGroup(jPanel22Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                    .addComponent(jLabel43)
                                    .addComponent(jCheckBox7))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                .addComponent(jLabel40))
                            .addGroup(jPanel22Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                .addComponent(jLabel45)
                                .addComponent(jCheckBox8)))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(jLabel39))
                    .addGroup(javax.swing.GroupLayout.Alignment.LEADING, jPanel22Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                        .addComponent(jCheckBox12)
                        .addGroup(jPanel22Layout.createSequentialGroup()
                            .addGroup(jPanel22Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                .addComponent(jLabel46)
                                .addGroup(jPanel22Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                                    .addGroup(jPanel22Layout.createSequentialGroup()
                                        .addComponent(jCheckBox10)
                                        .addGap(28, 28, 28))
                                    .addComponent(jCheckBox11)))
                            .addGap(9, 9, 9)
                            .addComponent(jLabel44)
                            .addGap(3, 3, 3))))
                .addGap(52, 52, 52)
                .addComponent(jLabel47)
                .addGap(18, 18, 18)
                .addGroup(jPanel22Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel48)
                    .addComponent(jCheckBox13))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel22Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jCheckBox16)
                    .addComponent(jLabel51))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGroup(jPanel22Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jCheckBox15)
                    .addGroup(jPanel22Layout.createSequentialGroup()
                        .addGroup(jPanel22Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(jLabel49)
                            .addComponent(jCheckBox14))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(jLabel50)))
                .addContainerGap())
        );

        jLabel16.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel16.setText("Danh sách tài khoản");

        javax.swing.GroupLayout jPanel9Layout = new javax.swing.GroupLayout(jPanel9);
        jPanel9.setLayout(jPanel9Layout);
        jPanel9Layout.setHorizontalGroup(
            jPanel9Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel9Layout.createSequentialGroup()
                .addGroup(jPanel9Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel9Layout.createSequentialGroup()
                        .addContainerGap()
                        .addGroup(jPanel9Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                            .addComponent(jScrollPane6, javax.swing.GroupLayout.PREFERRED_SIZE, 0, Short.MAX_VALUE)
                            .addComponent(jPanel10, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                        .addGap(18, 18, 18)
                        .addComponent(jPanel22, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(jPanel9Layout.createSequentialGroup()
                        .addGap(146, 146, 146)
                        .addComponent(jLabel16)))
                .addContainerGap(38, Short.MAX_VALUE))
        );
        jPanel9Layout.setVerticalGroup(
            jPanel9Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel9Layout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(jLabel16)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel9Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel9Layout.createSequentialGroup()
                        .addComponent(jScrollPane6, javax.swing.GroupLayout.PREFERRED_SIZE, 0, Short.MAX_VALUE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jPanel10, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addComponent(jPanel22, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );

        javax.swing.GroupLayout jPanel8Layout = new javax.swing.GroupLayout(jPanel8);
        jPanel8.setLayout(jPanel8Layout);
        jPanel8Layout.setHorizontalGroup(
            jPanel8Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel8Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel8Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jPanel9, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(jPanel21, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );
        jPanel8Layout.setVerticalGroup(
            jPanel8Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel8Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jPanel21, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jPanel9, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addContainerGap())
        );

        jTabbedPane1.addTab("Cấp quyền tài khoản", jPanel8);

        javax.swing.GroupLayout jPanel6Layout = new javax.swing.GroupLayout(jPanel6);
        jPanel6.setLayout(jPanel6Layout);
        jPanel6Layout.setHorizontalGroup(
            jPanel6Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel6Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel6Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jPanel1, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(jTabbedPane1))
                .addContainerGap())
        );
        jPanel6Layout.setVerticalGroup(
            jPanel6Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel6Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jPanel1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jTabbedPane1)
                .addContainerGap())
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jPanel6, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jPanel6, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void btnQuitClickedActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnQuitClickedActionPerformed
        int choice = JOptionPane.showConfirmDialog(this, "Bạn có muốn thoát?", "Xác nhận thoát", JOptionPane.YES_NO_OPTION);
        if (choice == JOptionPane.YES_OPTION) {
            DatabaseConnection.closeConnection();
            this.dispose();
            new View.Login().setVisible(true);
        } else {
            return;
        }
    }//GEN-LAST:event_btnQuitClickedActionPerformed

    private void btnAccoutActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAccoutActionPerformed
        srIndex = tblAccountDivide.getSelectedRow();
        String typeStr = jComboBox2.getSelectedItem().toString();
        int type = typeStr.equals("admin") ? 0 : 1;

        if (srIndex != -1) {
            String username = jTextField1.getText();
            
            String query = "UPDATE account SET account_type = ? WHERE username = ?";
            
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setInt(1, type);
                pstmt.setString(2, username);
                
                int rowsAffected = pstmt.executeUpdate();
                if (rowsAffected > 0) {
                    JOptionPane.showMessageDialog(null, "Đã cập nhật quyền thành công!");
                    loadAccounts();
                } else {
                    JOptionPane.showMessageDialog(null, "Tài khoản không tồn tại!");
                }
            } catch (SQLException ex) {
                Logger.getLogger(Admin.class.getName()).log(Level.SEVERE, null, ex);
                JOptionPane.showMessageDialog(null, "Lỗi cập nhật quyền: " + ex.getMessage());
            }
        } else {
            JOptionPane.showMessageDialog(null, "Chưa chọn bản ghi!");
        }
    }//GEN-LAST:event_btnAccoutActionPerformed

    // Xử lý khi click vào bảng tài khoản -> hiển thị thông tin lên form
    private void tblAccountDivideMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_tblAccountDivideMouseClicked
        model = (DefaultTableModel) tblAccountDivide.getModel();
        srIndex = tblAccountDivide.getSelectedRow();
        if (srIndex >= 0) {
            jTextField1.setText(model.getValueAt(srIndex, 0).toString());
            String type = model.getValueAt(srIndex, 2).toString();
            if (type.equals("Admin")) {
                jComboBox2.setSelectedItem("admin");
            } else {
                jComboBox2.setSelectedItem("employee");
            }
        }
    }//GEN-LAST:event_tblAccountDivideMouseClicked

    // Xuất danh sách phòng ban ra Excel hoặc PDF
    private void btnPrintDpmListActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnPrintDpmListActionPerformed
        Object[] options = {"Xuất Excel (.csv)", "In / Xuất PDF", "Hủy"};
        int choice = JOptionPane.showOptionDialog(this, 
                "Bạn muốn xuất danh sách phòng ban theo định dạng nào?", 
                "Tùy chọn xuất dữ liệu", 
                JOptionPane.YES_NO_CANCEL_OPTION, 
                JOptionPane.QUESTION_MESSAGE, 
                null, 
                options, 
                options[0]);

        if (choice == 0) {
            // Xuất ra Excel (CSV)
            exportDepartmentListToExcel();
        } else if (choice == 1) {
            // In hoặc Lưu PDF thông qua Driver máy in
            try {
                MessageFormat header = new MessageFormat("Thông tin về phòng ban");
                MessageFormat footer = new MessageFormat("Trang {0,number, integer}");
                tableDepartment.print(JTable.PrintMode.FIT_WIDTH, header, footer);
            } catch (Exception e) {
                Logger.getLogger(Department.class.getName()).log(Level.SEVERE, null, e);
                JOptionPane.showMessageDialog(this, "Lỗi khi in: " + e.getMessage());
            }
        }
    }//GEN-LAST:event_btnPrintDpmListActionPerformed

    private void exportDepartmentListToExcel() {
        if (tableDepartment.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "Không có dữ liệu để xuất!");
            return;
        }

        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Lưu danh sách phòng ban");
        fileChooser.setFileFilter(new FileNameExtensionFilter("CSV File (*.csv)", "csv"));
        fileChooser.setSelectedFile(new File("DanhSachPhongBan.csv"));

        int userSelection = fileChooser.showSaveDialog(this);
        if (userSelection == JFileChooser.APPROVE_OPTION) {
            File fileToSave = fileChooser.getSelectedFile();
            if (!fileToSave.getName().toLowerCase().endsWith(".csv")) {
                fileToSave = new File(fileToSave.getParentFile(), fileToSave.getName() + ".csv");
            }

            try (BufferedWriter writer = new BufferedWriter(new java.io.OutputStreamWriter(new java.io.FileOutputStream(fileToSave), java.nio.charset.StandardCharsets.UTF_8))) {
                writer.write("\ufeff"); // BOM cho Excel hiển thị tiếng Việt
                
                DefaultTableModel model = (DefaultTableModel) tableDepartment.getModel();
                // Ghi tiêu đề
                for (int i = 0; i < model.getColumnCount(); i++) {
                    writer.write(model.getColumnName(i));
                    if (i < model.getColumnCount() - 1) writer.write(",");
                }
                writer.newLine();
                // Ghi dữ liệu
                for (int i = 0; i < model.getRowCount(); i++) {
                    for (int j = 0; j < model.getColumnCount(); j++) {
                        Object val = model.getValueAt(i, j);
                        String str = (val == null) ? "" : val.toString();
                        // Xử lý ký tự đặc biệt cho CSV
                        if (str.contains(",") || str.contains("\"") || str.contains("\n")) {
                            str = "\"" + str.replace("\"", "\"\"") + "\"";
                        }
                        writer.write(str);
                        if (j < model.getColumnCount() - 1) writer.write(",");
                    }
                    writer.newLine();
                }
                
                int open = JOptionPane.showConfirmDialog(this, "Xuất file thành công!\nBạn có muốn mở file ngay không?", "Mở file", JOptionPane.YES_NO_OPTION);
                if (open == JOptionPane.YES_OPTION && Desktop.isDesktopSupported()) {
                    Desktop.getDesktop().open(fileToSave);
                }
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Lỗi khi lưu file: " + ex.getMessage());
            }
        }
    }

    private void tableDepartmentMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_tableDepartmentMouseClicked
        model = (DefaultTableModel) tableDepartment.getModel();
        srIndex = tableDepartment.getSelectedRow();
        if (srIndex >= 0) {
            // Chuyển đổi chỉ số dòng từ View (đã sắp xếp) sang Model (dữ liệu gốc)
            int modelIndex = tableDepartment.convertRowIndexToModel(srIndex);
            txtDpmID.setText(model.getValueAt(modelIndex, 0).toString());
            txtDepartmentName.setText(model.getValueAt(modelIndex, 1).toString());
            txtDpmAddress.setText(model.getValueAt(modelIndex, 2).toString());
            txtDpmPhoneNumber.setText(model.getValueAt(modelIndex, 3).toString());
            txtDpmNote.setText(model.getValueAt(modelIndex, 5).toString());
        }
    }//GEN-LAST:event_tableDepartmentMouseClicked

    // Xóa phòng ban
    private void btnDeleteDpmActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnDeleteDpmActionPerformed
        removeDepartment();
    }//GEN-LAST:event_btnDeleteDpmActionPerformed

    private void btnUpdateDepartmentActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnUpdateDepartmentActionPerformed
        srIndex = tableDepartment.getSelectedRow();
        if (srIndex != -1) {
            int id = Integer.parseInt(txtDpmID.getText());
            
            String query = "UPDATE department SET department_name = ?, address = ?, " +
                          "phone_number = ?, notes = ? WHERE id = ?";
            
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setString(1, txtDepartmentName.getText());
                pstmt.setString(2, txtDpmAddress.getText());
                pstmt.setString(3, txtDpmPhoneNumber.getText());
                pstmt.setString(4, txtDpmNote.getText());
                pstmt.setInt(5, id);
                
                int rowsAffected = pstmt.executeUpdate();
                if (rowsAffected > 0) {
                    JOptionPane.showMessageDialog(null, "Đã sửa thông tin phòng ban!!");
                    loadDepartments();
                    clearDepartmentTextfields();
                    txtDpmID.setEditable(true);
                }
            } catch (SQLException ex) {
                Logger.getLogger(Admin.class.getName()).log(Level.SEVERE, null, ex);
                JOptionPane.showMessageDialog(null, "Lỗi cập nhật phòng ban: " + ex.getMessage());
            }
        } else {
            JOptionPane.showMessageDialog(null, "Chưa chọn bản ghi!");
        }
    }//GEN-LAST:event_btnUpdateDepartmentActionPerformed

    private void btnSaveDepartmentDataActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSaveDepartmentDataActionPerformed
        JOptionPane.showMessageDialog(null, "Dữ liệu đã được lưu tự động vào database!");
    }//GEN-LAST:event_btnSaveDepartmentDataActionPerformed

    private void btnAddDepartmentActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAddDepartmentActionPerformed
        if (txtDpmID.getText().isEmpty() || txtDepartmentName.getText().isEmpty() || 
            txtDpmAddress.getText().isEmpty() || txtDpmPhoneNumber.getText().isEmpty()) {
            JOptionPane.showMessageDialog(null, "Vui lòng nhập đầy đủ thông tin!");
        } else {
            if (isCheckDepartID(Integer.parseInt(txtDpmID.getText()))) {
                JOptionPane.showMessageDialog(null, "Mã phòng ban này đã tồn tại. Vui lòng nhập mã khác");
            } else {
                addDepartmentList();
            }
        }
    }//GEN-LAST:event_btnAddDepartmentActionPerformed

    private void btnSearchDpmActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSearchDpmActionPerformed
        searchDepartment();
    }//GEN-LAST:event_btnSearchDpmActionPerformed

    // Xuất danh sách nhân viên ra Excel hoặc PDF
    private void btnPrintEmpListActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnPrintEmpListActionPerformed
        Object[] options = {"Xuất Excel (.csv)", "In / Xuất PDF", "Hủy"};
        int choice = JOptionPane.showOptionDialog(this, 
                "Bạn muốn xuất danh sách nhân viên theo định dạng nào?", 
                "Tùy chọn xuất dữ liệu", 
                JOptionPane.YES_NO_CANCEL_OPTION, 
                JOptionPane.QUESTION_MESSAGE, 
                null, 
                options, 
                options[0]);

        if (choice == 0) {
            // Xuất ra Excel (CSV)
            exportEmployeeListToExcel();
        } else if (choice == 1) {
            // In hoặc Lưu PDF thông qua Driver máy in
            try {
                MessageFormat header = new MessageFormat("Danh sách nhân viên");
                MessageFormat footer = new MessageFormat("Trang {0,number, integer}");
                tableEmployee.print(JTable.PrintMode.FIT_WIDTH, header, footer);
            } catch (Exception e) {
                Logger.getLogger(Employee.class.getName()).log(Level.SEVERE, null, e);
                JOptionPane.showMessageDialog(this, "Lỗi khi in: " + e.getMessage());
            }
        }
    }//GEN-LAST:event_btnPrintEmpListActionPerformed

    private void exportEmployeeListToExcel() {
        if (tableEmployee.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "Không có dữ liệu để xuất!");
            return;
        }

        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Lưu danh sách nhân viên");
        fileChooser.setFileFilter(new FileNameExtensionFilter("CSV File (*.csv)", "csv"));
        fileChooser.setSelectedFile(new File("DanhSachNhanVien.csv"));

        int userSelection = fileChooser.showSaveDialog(this);
        if (userSelection == JFileChooser.APPROVE_OPTION) {
            File fileToSave = fileChooser.getSelectedFile();
            if (!fileToSave.getName().toLowerCase().endsWith(".csv")) {
                fileToSave = new File(fileToSave.getParentFile(), fileToSave.getName() + ".csv");
            }

            try (BufferedWriter writer = new BufferedWriter(new java.io.OutputStreamWriter(new java.io.FileOutputStream(fileToSave), java.nio.charset.StandardCharsets.UTF_8))) {
                writer.write("\ufeff"); // BOM cho Excel hiển thị tiếng Việt
                
                DefaultTableModel model = (DefaultTableModel) tableEmployee.getModel();
                // Ghi tiêu đề
                for (int i = 0; i < model.getColumnCount(); i++) {
                    writer.write(model.getColumnName(i));
                    if (i < model.getColumnCount() - 1) writer.write(",");
                }
                writer.newLine();
                // Ghi dữ liệu
                for (int i = 0; i < model.getRowCount(); i++) {
                    for (int j = 0; j < model.getColumnCount(); j++) {
                        Object val = model.getValueAt(i, j);
                        String str = (val == null) ? "" : val.toString();
                        // Xử lý ký tự đặc biệt cho CSV
                        if (str.contains(",") || str.contains("\"") || str.contains("\n")) {
                            str = "\"" + str.replace("\"", "\"\"") + "\"";
                        }
                        writer.write(str);
                        if (j < model.getColumnCount() - 1) writer.write(",");
                    }
                    writer.newLine();
                }
                
                int open = JOptionPane.showConfirmDialog(this, "Xuất file thành công!\nBạn có muốn mở file ngay không?", "Mở file", JOptionPane.YES_NO_OPTION);
                if (open == JOptionPane.YES_OPTION && Desktop.isDesktopSupported()) {
                    Desktop.getDesktop().open(fileToSave);
                }
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Lỗi khi lưu file: " + ex.getMessage());
            }
        }
    }//GEN-LAST:event_btnPrintEmpListActionPerformed

    // Chức năng thống kê nâng cao (chọn cột hiển thị, lọc theo tuổi)
    private void btnStatisticsActionPerformed(java.awt.event.ActionEvent evt) {
        if (employeesList.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Danh sách nhân viên trống!");
            return;
        }

        // Container panel
        javax.swing.JPanel mainPanel = new javax.swing.JPanel(new java.awt.BorderLayout(0, 10));

        // 1. Panel chọn các cột thông tin
        javax.swing.JPanel columnPanel = new javax.swing.JPanel(new java.awt.GridLayout(0, 2, 10, 5));
        columnPanel.setBorder(javax.swing.BorderFactory.createTitledBorder("Chọn thông tin hiển thị"));
        
        javax.swing.JCheckBox cbId = new javax.swing.JCheckBox("Mã nhân viên", true);
        javax.swing.JCheckBox cbName = new javax.swing.JCheckBox("Họ và tên", true);
        javax.swing.JCheckBox cbDob = new javax.swing.JCheckBox("Ngày sinh");
        javax.swing.JCheckBox cbAge = new javax.swing.JCheckBox("Tuổi");
        javax.swing.JCheckBox cbGender = new javax.swing.JCheckBox("Giới tính");
        javax.swing.JCheckBox cbHometown = new javax.swing.JCheckBox("Quê quán");
        javax.swing.JCheckBox cbPhone = new javax.swing.JCheckBox("Số điện thoại");
        javax.swing.JCheckBox cbEmail = new javax.swing.JCheckBox("Email");
        javax.swing.JCheckBox cbAddress = new javax.swing.JCheckBox("Địa chỉ");
        javax.swing.JCheckBox cbHireDate = new javax.swing.JCheckBox("Ngày vào làm");
        javax.swing.JCheckBox cbSalary = new javax.swing.JCheckBox("Lương");
        javax.swing.JCheckBox cbDept = new javax.swing.JCheckBox("Phòng ban", true);
        javax.swing.JCheckBox cbPos = new javax.swing.JCheckBox("Chức vụ", true);
        
        columnPanel.add(cbId);        columnPanel.add(cbName);
        columnPanel.add(cbDob);       columnPanel.add(cbAge);
        columnPanel.add(cbGender);    columnPanel.add(cbHometown);
        columnPanel.add(cbPhone);     columnPanel.add(cbEmail);
        columnPanel.add(cbAddress);   columnPanel.add(cbHireDate);
        columnPanel.add(cbSalary);    columnPanel.add(cbDept);
        columnPanel.add(cbPos);

        // 2. Panel bộ lọc
        javax.swing.JPanel filterPanel = new javax.swing.JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT));
        filterPanel.setBorder(javax.swing.BorderFactory.createTitledBorder("Bộ lọc"));
        
        javax.swing.JCheckBox cbFilterAge = new javax.swing.JCheckBox("Lọc theo độ tuổi từ:");
        javax.swing.JTextField txtMinAge = new javax.swing.JTextField(5);
        javax.swing.JLabel lblTo = new javax.swing.JLabel("đến");
        javax.swing.JTextField txtMaxAge = new javax.swing.JTextField(5);
        
        filterPanel.add(cbFilterAge);
        filterPanel.add(txtMinAge);
        filterPanel.add(lblTo);
        filterPanel.add(txtMaxAge);
        
        mainPanel.add(columnPanel, java.awt.BorderLayout.CENTER);
        mainPanel.add(filterPanel, java.awt.BorderLayout.SOUTH);

        int result = JOptionPane.showConfirmDialog(this, mainPanel, "Tùy chọn báo cáo nhân sự", 
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (result != JOptionPane.OK_OPTION) {
            return;
        }
        
        // Parse filter values
        int minAge = -1;
        int maxAge = -1;
        if (cbFilterAge.isSelected()) {
            try {
                if (!txtMinAge.getText().trim().isEmpty()) minAge = Integer.parseInt(txtMinAge.getText().trim());
                if (!txtMaxAge.getText().trim().isEmpty()) maxAge = Integer.parseInt(txtMaxAge.getText().trim());
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(this, "Độ tuổi phải là số nguyên hợp lệ!");
                return;
            }
        }

        // Filter list
        List<Employee> filteredList = new ArrayList<>();
        for (Employee e : employeesList) {
            if (cbFilterAge.isSelected()) {
                int ageVal = -1;
                try {
                    if (e.getDateOfBirth() != null && !e.getDateOfBirth().isEmpty()) {
                        java.time.format.DateTimeFormatter formatter = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy");
                        java.time.LocalDate birthDate = java.time.LocalDate.parse(e.getDateOfBirth(), formatter);
                        java.time.LocalDate currentDate = java.time.LocalDate.now();
                        ageVal = java.time.Period.between(birthDate, currentDate).getYears();
                    }
                } catch (Exception ex) {}
                
                if (ageVal == -1) continue; // Skip invalid DOB if filtering
                if (minAge != -1 && ageVal < minAge) continue;
                if (maxAge != -1 && ageVal > maxAge) continue;
            }
            filteredList.add(e);
        }

        if (filteredList.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Không tìm thấy nhân viên nào thỏa mãn điều kiện lọc!");
            return;
        }

        // 3. Xử lý dữ liệu và tạo báo cáo
        StringBuilder sb = new StringBuilder();
        sb.append("=== DANH SÁCH NHÂN VIÊN TÙY CHỌN ===\n");
        sb.append("Ngày xuất báo cáo: ").append(new SimpleDateFormat("dd/MM/yyyy HH:mm:ss").format(new java.util.Date())).append("\n\n");
        sb.append("Tổng số nhân viên: ").append(filteredList.size()).append("\n");
        if (cbFilterAge.isSelected()) {
             sb.append("Điều kiện lọc: Độ tuổi ");
             if (minAge != -1) sb.append("từ ").append(minAge).append(" ");
             if (maxAge != -1) sb.append("đến ").append(maxAge);
             sb.append("\n");
        }
        sb.append("--------------------------------------------------------------------------------\n\n");
        
        int count = 1;
        for (Employee e : filteredList) {
            sb.append(count++).append(". ");
            List<String> details = new ArrayList<>();
            
            if (cbId.isSelected()) details.add("Mã: " + e.getEmployeeCode());
            if (cbName.isSelected()) details.add("Tên: " + e.getFullName());
            if (cbDob.isSelected()) details.add("NS: " + e.getDateOfBirth());
            if (cbAge.isSelected()) {
                String age = "";
                try {
                    if (e.getDateOfBirth() != null && !e.getDateOfBirth().isEmpty()) {
                        java.time.format.DateTimeFormatter formatter = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy");
                        java.time.LocalDate birthDate = java.time.LocalDate.parse(e.getDateOfBirth(), formatter);
                        java.time.LocalDate currentDate = java.time.LocalDate.now();
                        int ageVal = java.time.Period.between(birthDate, currentDate).getYears();
                        age = String.valueOf(ageVal);
                    }
                } catch (Exception ex) {}
                details.add("Tuổi: " + age);
            }
            if (cbGender.isSelected()) details.add("GT: " + e.getGender());
            if (cbHometown.isSelected()) details.add("Quê: " + e.getHometown());
            if (cbPhone.isSelected()) details.add("SĐT: " + e.getPhoneNumber());
            if (cbEmail.isSelected()) details.add("Email: " + e.getEmail());
            if (cbAddress.isSelected()) details.add("ĐC: " + e.getAddress());
            if (cbHireDate.isSelected()) details.add("Vào làm: " + e.getHireDate());
            if (cbSalary.isSelected()) details.add("Lương: " + String.format("%,.0f", e.getSalary()));
            if (cbDept.isSelected()) details.add("Phòng: " + e.getDepartmentName());
            if (cbPos.isSelected()) details.add("CV: " + e.getPositionName());

            sb.append(String.join(" | ", details)).append("\n");
            
            // Thêm dòng kẻ mờ nếu chọn nhiều cột để dễ nhìn
            if (details.size() > 5) {
                sb.append("   ----------------------------------------------------------------\n");
            }
        }
        
        // Hiển thị trong JTextArea để dễ đọc và copy
        javax.swing.JTextArea textArea = new javax.swing.JTextArea(sb.toString());
        textArea.setEditable(false);
        textArea.setFont(new java.awt.Font("Monospaced", 0, 12));
        javax.swing.JScrollPane scrollPane = new javax.swing.JScrollPane(textArea);
        scrollPane.setPreferredSize(new java.awt.Dimension(450, 400));
        
        Object[] options = {"Đóng", "Xuất File Text", "In/Xuất PDF"};
        int exportResult = JOptionPane.showOptionDialog(this, scrollPane, "Thống kê chi tiết",
                JOptionPane.YES_NO_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE, null, options, options[0]);
                
        if (exportResult == 1) { // Xuất File Text
            exportStatisticsToFile(sb.toString());
        } else if (exportResult == 2) { // In/Xuất PDF
            try {
                textArea.print();
            } catch (java.awt.print.PrinterException ex) {
                JOptionPane.showMessageDialog(this, "Lỗi in ấn: " + ex.getMessage());
            }
        }
    }

    private void exportStatisticsToFile(String content) {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Lưu báo cáo thống kê");
        fileChooser.setSelectedFile(new File("BaoCaoThongKe.txt"));
        
        int userSelection = fileChooser.showSaveDialog(this);
        if (userSelection == JFileChooser.APPROVE_OPTION) {
            File fileToSave = fileChooser.getSelectedFile();
            // Đảm bảo đuôi .txt
            if (!fileToSave.getName().toLowerCase().endsWith(".txt")) {
                fileToSave = new File(fileToSave.getParentFile(), fileToSave.getName() + ".txt");
            }
            
            try (BufferedWriter writer = new BufferedWriter(new FileWriter(fileToSave))) {
                writer.write(content);
                JOptionPane.showMessageDialog(this, "Đã lưu file thành công:\n" + fileToSave.getAbsolutePath());
            } catch (IOException e) {
                JOptionPane.showMessageDialog(this, "Lỗi khi lưu file: " + e.getMessage());
            }
        }
    }

    private void btnUploadActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnUploadActionPerformed
        JFileChooser fileChooser = new JFileChooser();
        FileNameExtensionFilter filter = new FileNameExtensionFilter("Image files", "jpg", "jpeg", "png", "gif");
        fileChooser.setFileFilter(filter);
        int returnValue = fileChooser.showOpenDialog(null);
        if (returnValue == JFileChooser.APPROVE_OPTION) {
            File selectedFile = fileChooser.getSelectedFile();
            ImageIcon imageIcon = new ImageIcon(selectedFile.getAbsolutePath());
            Image image = imageIcon.getImage().getScaledInstance(labelImg.getWidth(), labelImg.getHeight(), Image.SCALE_SMOOTH);
            labelImg.setIcon(new ImageIcon(image));
            try {
                saveImage(selectedFile);
                checkImg = true;
            } catch (IOException ex) {
                Logger.getLogger(Admin.class.getName()).log(Level.SEVERE, null, ex);
            }

        } else {
            checkImg = false;
        }
    }//GEN-LAST:event_btnUploadActionPerformed

    private void txtPhoneNumKeyTyped(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_txtPhoneNumKeyTyped
        char c = evt.getKeyChar();
        if (!Character.isDigit(c) && c != '\b') {
            evt.consume();
        } else if (Character.isDigit(c) && txtPhoneNum.getText().length() >= 10) {
            evt.consume();
        }
    }//GEN-LAST:event_txtPhoneNumKeyTyped

    private void tableEmployeeMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_tableEmployeeMouseClicked
        model = (DefaultTableModel) tableEmployee.getModel();
        srIndex = tableEmployee.getSelectedRow();
        if (srIndex >= 0) {
            // Chuyển đổi chỉ số dòng từ View (đã sắp xếp) sang Model (dữ liệu gốc)
            int modelIndex = tableEmployee.convertRowIndexToModel(srIndex);
            
            txtMaNV.setText(model.getValueAt(modelIndex, 0).toString());
            txtMaNV.setEditable(false);
            txtHoTen.setText(model.getValueAt(modelIndex, 1).toString());

            String birthTime = model.getValueAt(modelIndex, 2).toString();
            if (!birthTime.isEmpty()) {
                String[] parts = birthTime.split("/");
                if (parts.length == 3) {
                    birthDay.setSelectedItem(parts[0]);
                    birthMonth.setSelectedItem(parts[1]);
                    birthYear.setSelectedItem(parts[2]);
                }
            }

            String gender = model.getValueAt(modelIndex, 3).toString();
            if ("Nam".equalsIgnoreCase(gender)) {
                rdoMale.setSelected(true);
            } else {
                rdoFemale.setSelected(true);
            }
            
            txtHomeTown.setText(model.getValueAt(modelIndex, 4).toString());
            txtPhoneNum.setText(model.getValueAt(modelIndex, 5).toString());
            txtEmail.setText(model.getValueAt(modelIndex, 6).toString());
            txtContactAddress.setText(model.getValueAt(modelIndex, 7).toString());
            String hDate = model.getValueAt(modelIndex, 8).toString();
            if (!hDate.isEmpty()) {
                String[] parts = hDate.split("/");
                if (parts.length == 3) {
                    cmbHireDay.setSelectedItem(parts[0]);
                    cmbHireMonth.setSelectedItem(parts[1]);
                    cmbHireYear.setSelectedItem(parts[2]);
                }
            }
            salary.setText(model.getValueAt(modelIndex, 9).toString());

            String department = model.getValueAt(modelIndex, 10).toString();
            CbxDepartmentFromET.setSelectedItem(department);

            txtPosition.setText(model.getValueAt(modelIndex, 11).toString());
            String image_path = model.getValueAt(modelIndex, 12).toString();
            if (image_path != null && !image_path.isEmpty()) {
                ImageIcon imageIcon = new ImageIcon(image_path);
                Image originImage = imageIcon.getImage();

                Image resizedImage = originImage.getScaledInstance(labelImg.getWidth(), labelImg.getHeight(), Image.SCALE_SMOOTH);
                ImageIcon resizeIcon = new ImageIcon(resizedImage);
                labelImg.setIcon(resizeIcon);
            } else {
                labelImg.setIcon(null);
            }
        }
    }//GEN-LAST:event_tableEmployeeMouseClicked

    private void btnDeleteEmployeeActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnDeleteEmployeeActionPerformed
        removeEmployeeFromTable();
    }//GEN-LAST:event_btnDeleteEmployeeActionPerformed

    private void btnUpdateEmployeeActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnUpdateEmployeeActionPerformed
        srIndex = tableEmployee.getSelectedRow();
        if (srIndex != -1) {
            int id = Integer.parseInt(txtMaNV.getText());
            
            // Parse dates
            Date dob = parseDate(birthDay.getSelectedItem() + "/" + birthMonth.getSelectedItem() + "/" + birthYear.getSelectedItem());
            String hireDateStr = cmbHireDay.getSelectedItem() + "/" + cmbHireMonth.getSelectedItem() + "/" + cmbHireYear.getSelectedItem();
            Date hireDateParsed = parseDate(hireDateStr);
            
            // Get department and position IDs
            int deptId = getDepartmentId(CbxDepartmentFromET.getSelectedItem().toString());
            int posId = getPositionId(txtPosition.getText());
            
            String query = "UPDATE employee SET full_name = ?, date_of_birth = ?, gender = ?, " +
                          "hometown = ?, phone_number = ?, email = ?, address = ?, " +
                          "hire_date = ?, salary = ?, department_id = ?, position_id = ?";
            
            if (checkImg) {
                query += ", image_path = ?";
            }
            query += " WHERE id = ?";
            
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                int paramIndex = 1;
                pstmt.setString(paramIndex++, txtHoTen.getText());
                pstmt.setDate(paramIndex++, dob);
                pstmt.setString(paramIndex++, rdoMale.isSelected() ? "Nam" : "Nữ");
                pstmt.setString(paramIndex++, txtHomeTown.getText());
                pstmt.setString(paramIndex++, txtPhoneNum.getText());
                pstmt.setString(paramIndex++, txtEmail.getText());
                pstmt.setString(paramIndex++, txtContactAddress.getText());
                pstmt.setDate(paramIndex++, hireDateParsed);
                pstmt.setDouble(paramIndex++, Double.parseDouble(salary.getText()));
                pstmt.setInt(paramIndex++, deptId);
                pstmt.setInt(paramIndex++, posId);
                
                if (checkImg) {
                    pstmt.setString(paramIndex++, "ImgEmployee\\\\" + getFileName);
                }
                
                pstmt.setInt(paramIndex++, id);
                
                int rowsAffected = pstmt.executeUpdate();
                if (rowsAffected > 0) {
                    JOptionPane.showMessageDialog(null, "Đã sửa thông tin nhân viên!!");
                    loadEmployees();
                    clearEmployeeTextFields();
                    txtMaNV.setEditable(true);
                }
            } catch (SQLException ex) {
                Logger.getLogger(Admin.class.getName()).log(Level.SEVERE, null, ex);
                JOptionPane.showMessageDialog(null, "Lỗi cập nhật nhân viên: " + ex.getMessage());
            }
        } else {
            JOptionPane.showMessageDialog(null, "Chưa chọn bản ghi!");
        }
    }//GEN-LAST:event_btnUpdateEmployeeActionPerformed

    private void btnSaveEmployeeDataActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSaveEmployeeDataActionPerformed
        JOptionPane.showMessageDialog(null, "Dữ liệu đã được lưu tự động vào database!");
    }//GEN-LAST:event_btnSaveEmployeeDataActionPerformed

    private void btnAddEmployeeActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAddEmployeeActionPerformed
        if (txtMaNV.getText().isEmpty() || txtHoTen.getText().isEmpty()
                || txtHomeTown.getText().isEmpty()
                || txtEmail.getText().isEmpty() || txtContactAddress.getText().isEmpty()
                || salary.getText().isEmpty() || !checkDepartmentIsSelected()
                || txtPosition.getText().isEmpty() || txtPhoneNum.getText().isEmpty()
                || !checkBirthdayIsSelected() || !checkImg) {
            JOptionPane.showMessageDialog(null, "Vui lòng nhập đầy đủ thông tin!");
        } else {
            if (isCheckEmpID(Integer.parseInt(txtMaNV.getText()))) {
                JOptionPane.showMessageDialog(null, "Mã nhân viên này đã tồn tại. "
                        + "Vui lòng nhập mã nhân viên khác");
            } else {
                addEmployeeList();
            }
        }
    }//GEN-LAST:event_btnAddEmployeeActionPerformed

    private void btnSearchEmpActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSearchEmpActionPerformed
        searchEmployee();
    }//GEN-LAST:event_btnSearchEmpActionPerformed

    private void btnDelAccActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnDelAccActionPerformed
        removeAccount();
    }//GEN-LAST:event_btnDelAccActionPerformed

    private void txtDpmPhoneNumberKeyTyped(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_txtDpmPhoneNumberKeyTyped
        if (!Character.isDigit(evt.getKeyChar())) {
            evt.consume();
        }
    }//GEN-LAST:event_txtDpmPhoneNumberKeyTyped

    private boolean checkPhoneNumber() {
        if (txtPhoneNum.getText().trim().length() < 10 || txtPhoneNum.getText().trim().length() > 12) {
            return false;
        }
        if (txtDpmPhoneNumber.getText().trim().length() < 10 || txtDpmPhoneNumber.getText().trim().length() > 12) {
            return false;
        }

        return true;
    }

    private boolean checkEmail() {
        if (!txtEmail.getText().trim().matches(EMAIL_PATTERN)) {
            return false;
        }
        return true;
    }
    

    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        /* Set the Nimbus look and feel */
        //<editor-fold defaultstate="collapsed" desc=" Look and feel setting code (optional) ">
        /* If Nimbus (introduced in Java SE 6) is not available, stay with the default look and feel.
         * For details see http://download.oracle.com/javase/tutorial/uiswing/lookandfeel/plaf.html 
         */
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ClassNotFoundException ex) {
            java.util.logging.Logger.getLogger(Admin.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        } catch (InstantiationException ex) {
            java.util.logging.Logger.getLogger(Admin.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        } catch (IllegalAccessException ex) {
            java.util.logging.Logger.getLogger(Admin.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        } catch (javax.swing.UnsupportedLookAndFeelException ex) {
            java.util.logging.Logger.getLogger(Admin.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(new Runnable() {
            public void run() {
                // Chạy Login thay vì Admin trực tiếp
                new View.Login().setVisible(true);
            }
        });
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    javax.swing.JComboBox<String> CbxDepartmentFromET;
    javax.swing.JComboBox<String> birthDay;
    javax.swing.JComboBox<String> birthMonth;
    javax.swing.JComboBox<String> birthYear;
    javax.swing.JComboBox<String> cbxFilterDepartment;
    javax.swing.JButton btnAccout;
    javax.swing.JButton btnAddDepartment;
    javax.swing.JButton btnAddEmployee;
    javax.swing.JButton btnDelAcc;
    javax.swing.JButton btnFilterSalary;
    javax.swing.JButton btnExportSalary;
    javax.swing.JButton btnDeleteDpm;
    javax.swing.JButton btnDeleteEmployee;
    javax.swing.JButton btnPrintDpmList;
    javax.swing.JButton btnPrintEmpList;
    javax.swing.JButton btnStatistics;
    javax.swing.JButton btnQuitClicked;
    javax.swing.JButton btnSaveDepartmentData;
    javax.swing.JButton btnSaveEmployeeData;
    javax.swing.JButton btnSearchDpm;
    javax.swing.JButton btnSearchEmp;
    javax.swing.JButton btnUpdateDepartment;
    javax.swing.JButton btnUpdateEmployee;
    javax.swing.JButton btnUpload;
    javax.swing.JPanel pnlAdminCalendar;
    javax.swing.JComboBox<String> cmbHireDay;
    javax.swing.JComboBox<String> cmbHireMonth;
    javax.swing.JComboBox<String> cmbHireYear;
    javax.swing.JComboBox<String> cmbSalaryMonth;
    javax.swing.JComboBox<String> cmbSalaryYear;
    javax.swing.JCheckBox jCheckBox1;
    javax.swing.JCheckBox jCheckBox10;
    javax.swing.JCheckBox jCheckBox11;
    javax.swing.JCheckBox jCheckBox12;
    javax.swing.JCheckBox jCheckBox13;
    javax.swing.JCheckBox jCheckBox14;
    javax.swing.JCheckBox jCheckBox15;
    javax.swing.JCheckBox jCheckBox16;
    javax.swing.JCheckBox jCheckBox2;
    javax.swing.JCheckBox jCheckBox3;
    javax.swing.JCheckBox jCheckBox4;
    javax.swing.JCheckBox jCheckBox5;
    javax.swing.JCheckBox jCheckBox6;
    javax.swing.JCheckBox jCheckBox7;
    javax.swing.JCheckBox jCheckBox8;
    javax.swing.JCheckBox jCheckBox9;
    javax.swing.JComboBox<String> jComboBox2;
    javax.swing.JLabel jLabel1;
    javax.swing.JLabel jLabel10;
    javax.swing.JLabel jLabel11;
    javax.swing.JLabel jLabel12;
    javax.swing.JLabel jLabel13;
    javax.swing.JLabel jLabel14;
    javax.swing.JLabel jLabel15;
    javax.swing.JLabel jLabel16;
    javax.swing.JLabel jLabel17;
    javax.swing.JLabel jLabel18;
    javax.swing.JLabel jLabel19;
    javax.swing.JLabel jLabel2;
    javax.swing.JLabel jLabel20;
    javax.swing.JLabel jLabel21;
    javax.swing.JLabel jLabel22;
    javax.swing.JLabel jLabel23;
    javax.swing.JLabel jLabel24;
    javax.swing.JLabel jLabel25;
    javax.swing.JLabel jLabel26;
    javax.swing.JLabel jLabel27;
    javax.swing.JLabel jLabel28;
    javax.swing.JLabel jLabel29;
    javax.swing.JLabel jLabel3;
    javax.swing.JLabel jLabel30;
    javax.swing.JLabel jLabel31;
    javax.swing.JLabel jLabel32;
    javax.swing.JLabel jLabel33;
    javax.swing.JLabel jLabel34;
    javax.swing.JLabel jLabel35;
    javax.swing.JLabel jLabel36;
    javax.swing.JLabel jLabel37;
    javax.swing.JLabel jLabel38;
    javax.swing.JLabel jLabel39;
    javax.swing.JLabel jLabel4;
    javax.swing.JLabel jLabel40;
    javax.swing.JLabel jLabel41;
    javax.swing.JLabel jLabel42;
    javax.swing.JLabel jLabel43;
    javax.swing.JLabel jLabel44;
    javax.swing.JLabel jLabel45;
    javax.swing.JLabel jLabel46;
    javax.swing.JLabel jLabel47;
    javax.swing.JLabel jLabel48;
    javax.swing.JLabel jLabel49;
    javax.swing.JLabel jLabel5;
    javax.swing.JLabel jLabel50;
    javax.swing.JLabel jLabel51;
    javax.swing.JLabel jLabel52;
    javax.swing.JLabel jLabel53;
    javax.swing.JLabel jLabel54;
    javax.swing.JLabel jLabel6;
    javax.swing.JLabel jLabel7;
    javax.swing.JLabel jLabel8;
    javax.swing.JLabel jLabel9;
    javax.swing.JPanel jPanel1;
    javax.swing.JPanel jPanel10;
    javax.swing.JPanel jPanel11;
    javax.swing.JPanel jPanel12;
    javax.swing.JPanel jPanel13;
    javax.swing.JPanel jPanel14;
    javax.swing.JPanel jPanel17;
    javax.swing.JPanel jPanel18;
    javax.swing.JPanel jPanel2;
    javax.swing.JPanel jPanel21;
    javax.swing.JPanel jPanel22;
    javax.swing.JPanel jPanel27;
    javax.swing.JPanel jPanel3;
    javax.swing.JPanel jPanel5;
    javax.swing.JPanel jPanel6;
    javax.swing.JPanel jPanel7;
    javax.swing.JPanel jPanel8;
    javax.swing.JPanel jPanel9;
    javax.swing.JScrollPane jScrollPane1;
    javax.swing.JScrollPane jScrollPane2;
    javax.swing.JScrollPane jScrollPane4;
    javax.swing.JScrollPane jScrollPane6;
    javax.swing.JScrollPane jScrollPane9;
    javax.swing.JTabbedPane jTabbedPane1;
    javax.swing.JTextField jTextField1;
    javax.swing.JLabel labelImg;
    javax.swing.JTextField salary;
    javax.swing.JTable tableDepartment;
    javax.swing.JTable tableES;
    javax.swing.JTable tableEmployee;
    javax.swing.JTable tblAccountDivide;
    javax.swing.JTextField txtContactAddress;
    javax.swing.JTextField txtDepartmentName;
    javax.swing.JTextField txtDpmAddress;
    javax.swing.JTextField txtDpmID;
    javax.swing.JTextArea txtDpmNote;
    javax.swing.JTextField txtDpmPhoneNumber;
    javax.swing.JTextField txtEmail;
    javax.swing.JTextField txtFindDepartment;
    javax.swing.JTextField txtFindEmployee;
    javax.swing.JRadioButton rdoMale;
    javax.swing.JRadioButton rdoFemale;
    javax.swing.ButtonGroup bgGender;
    javax.swing.JTextField txtHoTen;
    javax.swing.JTextField txtHomeTown;
    javax.swing.JTextField txtMaNV;
    javax.swing.JTextField txtPhoneNum;
    javax.swing.JTextField txtPosition;
    // End of variables declaration//GEN-END:variables

    private void clearEmployeeTextFields() {
        txtMaNV.setText("");
        txtMaNV.setEditable(true);
        txtHoTen.setText("");
        txtHomeTown.setText("");
        bgGender.clearSelection();
        txtEmail.setText("");
        txtContactAddress.setText("");
        cmbHireDay.setSelectedIndex(-1);
        cmbHireMonth.setSelectedIndex(-1);
        cmbHireYear.setSelectedIndex(-1);
        salary.setText("");
        txtPosition.setText("");
        txtPhoneNum.setText("");
        labelImg.setIcon(null);
        CbxDepartmentFromET.setSelectedIndex(-1);
        birthDay.setSelectedIndex(-1);
        birthMonth.setSelectedIndex(-1);
        birthYear.setSelectedIndex(-1);
        checkImg = false;
    }

    private void clearDepartmentTextfields() {
        txtDpmID.setText("");
        txtDepartmentName.setText("");
        txtDpmAddress.setText("");
        txtDpmPhoneNumber.setText("");
        txtDpmNote.setText("");
    }
}
