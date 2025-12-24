package Employee;

import View.Login;
import javax.swing.JOptionPane;
import java.awt.Image;
import javax.swing.ImageIcon;
import javax.swing.JFileChooser;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Calendar;
import javax.swing.JPanel;
import java.awt.Color;
import javax.swing.JLabel;
import javax.swing.border.LineBorder;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JRadioButton;
import javax.swing.ButtonGroup;
import java.time.DayOfWeek;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// Thêm imports cho SQL
import Controller.DatabaseConnection;
import Model.Employee;
import Model.Department;
import Model.EmployeePosition;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.text.ParseException;
import java.util.logging.Level;
import java.util.logging.Logger;

public class Employees extends javax.swing.JFrame {

    private String getFileName;
    private boolean checkImg;
    private LocalDate currentMonth = LocalDate.now();
    private Map<LocalDate, String> workSchedule = new HashMap<>();
    private final double DAILY_SALARY = 180000.0;
    private DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private DateTimeFormatter dayMonthFormatter = DateTimeFormatter.ofPattern("dd/MM");
    private List<LocalDate> workingDays = new ArrayList<>();
    
    // Thêm biến cho database
    private Connection conn;
    private int accountId;
    private int employeeId;
    private Employee currentEmployee;
    
    /**
     * Creates new form Employees
     */
    public Employees(int accountId) {
        this.accountId = accountId;
        initComponents();
        conn = DatabaseConnection.getConnection(); // 1. Kết nối Cơ sở dữ liệu
        loadEmployeeData();         // 2. Tải thông tin cá nhân (Profile)
        initBirthdayComboboxes();   // 3. Khởi tạo dữ liệu cho các ô chọn ngày sinh
        initWorkSchedulePanel();    // 4. Vẽ giao diện lịch làm việc (Tab Đăng ký lịch)
        displayWorkWeek();          // 5. Hiển thị trạng thái làm việc của tuần hiện tại
        calculateSalary();          // 6. Tính toán lương và vẽ lịch chấm công (Tab Lương)
    }
    
    private void loadEmployeeData() {
        // Query kết hợp (JOIN) để lấy tên phòng ban và chức vụ thay vì chỉ lấy ID
        String query = "SELECT e.*, d.department_name, p.position_name " +
                      "FROM employee e " +
                      "LEFT JOIN department d ON e.department_id = d.id " +
                      "LEFT JOIN positions p ON e.position_id = p.id " +
                      "WHERE e.account_id = ?";
        
        try (PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setInt(1, accountId);
            ResultSet rs = pstmt.executeQuery();
            
            if (rs.next()) {
                employeeId = rs.getInt("id");
                
                // Tạo đối tượng Employee
                SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
                
                currentEmployee = new Employee(
                    rs.getInt("id"),
                    rs.getString("employee_code"),
                    rs.getString("full_name"),
                    rs.getDate("date_of_birth") != null ? 
                        sdf.format(rs.getDate("date_of_birth")) : "",
                    rs.getString("gender"),
                    rs.getString("hometown"),
                    rs.getString("phone_number"),
                    rs.getString("email"),
                    rs.getString("address"),
                    rs.getDate("hire_date") != null ? 
                        sdf.format(rs.getDate("hire_date")) : "",
                    rs.getDouble("salary"),
                    rs.getString("image_path"),
                    rs.getInt("department_id"),
                    rs.getInt("position_id"),
                    rs.getObject("account_id") != null ? rs.getInt("account_id") : null,
                    rs.getString("department_name"),
                    rs.getString("position_name")
                );
                
                // Hiển thị thông tin lên form
                txtEmployeeID.setText(currentEmployee.getEmployeeCode());
                txtFullName.setText(currentEmployee.getFullName());
                txtEmail.setText(currentEmployee.getEmail());
                txtHometown.setText(currentEmployee.getHometown());
                if ("Nam".equalsIgnoreCase(currentEmployee.getGender())) {
                    rdoMale.setSelected(true);
                } else {
                    rdoFemale.setSelected(true);
                }
                txtAddress.setText(currentEmployee.getAddress());
                txtPhone.setText(currentEmployee.getPhoneNumber());
                txtDepartment.setText(currentEmployee.getDepartmentName());
                
                // Set ngày sinh
                if (!currentEmployee.getDateOfBirth().isEmpty()) {
                    String[] parts = currentEmployee.getDateOfBirth().split("/");
                    if (parts.length == 3) {
                        cmbDay.setSelectedItem(parts[0]);
                        cmbMonth.setSelectedItem(parts[1]);
                        cmbYear.setSelectedItem(parts[2]);
                    }
                }
                
                // Load ảnh
                String imagePath = currentEmployee.getImagePath();
                if (imagePath != null && !imagePath.isEmpty()) {
                    ImageIcon imageIcon = new ImageIcon(imagePath);
                    Image image = imageIcon.getImage().getScaledInstance(
                        lblImage.getWidth(), lblImage.getHeight(), Image.SCALE_SMOOTH);
                    lblImage.setIcon(new ImageIcon(image));
                }
                
                // Load lịch làm việc
                loadWorkSchedule();
            } else {
                JOptionPane.showMessageDialog(this, "Không tìm thấy thông tin nhân viên!");
            }
        } catch (SQLException ex) {
            Logger.getLogger(Employees.class.getName()).log(Level.SEVERE, null, ex);
            JOptionPane.showMessageDialog(this, "Lỗi tải thông tin nhân viên: " + ex.getMessage());
        }
    }

    private void initBirthdayComboboxes() {
        // Ngày
        cmbDay.removeAllItems();
        for (int i = 1; i <= 31; i++) {
            cmbDay.addItem(String.format("%02d", i));
        }
        
        // Tháng
        cmbMonth.removeAllItems();
        for (int i = 1; i <= 12; i++) {
            cmbMonth.addItem(String.format("%02d", i));
        }
        
        // Năm (từ 1970 đến hiện tại)
        cmbYear.removeAllItems();
        int currentYear = Calendar.getInstance().get(Calendar.YEAR);
        for (int i = 1970; i <= currentYear; i++) {
            cmbYear.addItem(String.valueOf(i));
        }
    }
    
    // Tải dữ liệu lịch làm việc của tháng hiện tại từ DB
    private void loadWorkSchedule() {
        String query = "SELECT work_date, status FROM work_schedule " +
                      "WHERE employee_id = ? AND MONTH(work_date) = MONTH(CURDATE()) " +
                      "AND YEAR(work_date) = YEAR(CURDATE())";
        
        try (PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setInt(1, employeeId);
            ResultSet rs = pstmt.executeQuery();
            
            workSchedule.clear();
            while (rs.next()) {
                LocalDate date = rs.getDate("work_date").toLocalDate();
                String status = rs.getString("status");
                workSchedule.put(date, status);
            }
            
            updateWorkCalendar();
            displayWorkWeek();
            calculateSalary();
            drawSalaryCalendar();
        } catch (SQLException ex) {
            Logger.getLogger(Employees.class.getName()).log(Level.SEVERE, null, ex);
        }
    }
    
    private void initWorkSchedulePanel() {
        updateWorkCalendar();
    }
    
    // Vẽ giao diện lịch làm việc thủ công bằng JPanel
    private void updateWorkCalendar() {
        pnlCalendar.removeAll();
        
        // Lấy tháng và năm hiện tại
        YearMonth yearMonth = YearMonth.from(currentMonth);
        int daysInMonth = yearMonth.lengthOfMonth();
        
        // Tạo tiêu đề
        String monthName = yearMonth.getMonth().getDisplayName(TextStyle.FULL, new Locale("vi"));
        JLabel monthLabel = new JLabel(monthName + " " + yearMonth.getYear());
        monthLabel.setBounds(10, 10, 300, 30);
        monthLabel.setFont(new java.awt.Font("Segoe UI", 1, 16));
        pnlCalendar.add(monthLabel);
        
        // Cập nhật label tháng hiện tại
        lblCurrentMonth.setText("Tháng " + monthName + " " + yearMonth.getYear());
        
        // Tạo các ngày trong tháng
        int startX = 10;
        int startY = 50;
        int cellWidth = 50;
        int cellHeight = 50;
        int spacing = 5;
        
        int column = 0;
        for (int day = 1; day <= daysInMonth; day++) {
            LocalDate date = LocalDate.of(yearMonth.getYear(), yearMonth.getMonthValue(), day);
            DayOfWeek dayOfWeek = date.getDayOfWeek();
            
            // Tính vị trí dựa trên ngày trong tuần
            if (day == 1) {
                column = dayOfWeek.getValue() - 1; // Thứ 2 = 0, Chủ nhật = 6
            }
            
            int x = startX + (column * (cellWidth + spacing));
            int y = startY;
            
            JPanel dayPanel = new JPanel();
            dayPanel.setLayout(null);
            dayPanel.setBounds(x, y, cellWidth, cellHeight);
            dayPanel.setBorder(new LineBorder(Color.BLACK));
            
            // Hiển thị số ngày
            JLabel dayLabel = new JLabel(String.valueOf(day));
            dayLabel.setBounds(5, 5, 40, 20);
            
            // Kiểm tra trạng thái làm việc
            String status = workSchedule.get(date);
            if (status != null) {
                switch (status) {
                    case "WORKING":
                    case "ON_TIME":
                        dayPanel.setBackground(new Color(144, 238, 144)); // Xanh lá nhạt
                        break;
                    case "ABSENT":
                        dayPanel.setBackground(new Color(255, 182, 193)); // Hồng nhạt
                        break;
                    case "LATE":
                        dayPanel.setBackground(new Color(255, 255, 150)); // Vàng nhạt
                        break;
                    default:
                        dayPanel.setBackground(Color.WHITE);
                }
                dayLabel.setForeground(Color.BLACK);
            } else {
                dayPanel.setBackground(Color.WHITE);
                dayLabel.setForeground(Color.BLACK);
            }
            
            // Hiển thị thứ trong tuần (viết tắt)
            JLabel dayOfWeekLabel = new JLabel(getVietnameseDayOfWeek(dayOfWeek));
            dayOfWeekLabel.setBounds(5, 25, 40, 20);
            dayOfWeekLabel.setFont(new java.awt.Font("Segoe UI", 0, 10));
            dayOfWeekLabel.setForeground(Color.DARK_GRAY);
            
            // Thêm sự kiện click
            dayPanel.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    toggleWorkDay(date, dayPanel);
                }
                
                @Override
                public void mouseEntered(MouseEvent e) {
                    dayPanel.setBorder(new LineBorder(Color.BLUE, 2));
                }
                
                @Override
                public void mouseExited(MouseEvent e) {
                    dayPanel.setBorder(new LineBorder(Color.BLACK));
                }
            });
            
            dayPanel.add(dayLabel);
            dayPanel.add(dayOfWeekLabel);
            pnlCalendar.add(dayPanel);
            
            column++;
            if (column > 6) { // Sau chủ nhật, xuống dòng
                column = 0;
                startY += cellHeight + spacing;
            }
        }
        
        pnlCalendar.revalidate();
        pnlCalendar.repaint();
    }
    
    private String getVietnameseDayOfWeek(DayOfWeek dayOfWeek) {
        switch (dayOfWeek) {
            case MONDAY: return "T2";
            case TUESDAY: return "T3";
            case WEDNESDAY: return "T4";
            case THURSDAY: return "T5";
            case FRIDAY: return "T6";
            case SATURDAY: return "T7";
            case SUNDAY: return "CN";
            default: return "";
        }
    }
    
    // Xử lý logic khi click vào một ngày: Chuyển trạng thái (Đăng ký -> Đi làm -> Trễ -> Nghỉ)
    private void toggleWorkDay(LocalDate date, JPanel dayPanel) {
        String currentStatus = workSchedule.get(date);
        String newStatus;
        Color newColor;
        
        if (currentStatus == null || currentStatus.equals("ABSENT")) {
            newStatus = "WORKING";
            newColor = new Color(144, 238, 144);
        } else if (currentStatus.equals("WORKING")) {
            newStatus = "LATE";
            newColor = new Color(255, 255, 150);
        } else {
            newStatus = "ABSENT";
            newColor = new Color(255, 182, 193);
        }
        
        // Cập nhật database
        String query = "INSERT INTO work_schedule (employee_id, work_date, status) " +
                      "VALUES (?, ?, ?) " +
                      "ON DUPLICATE KEY UPDATE status = ?";
        
        try (PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setInt(1, employeeId);
            pstmt.setDate(2, Date.valueOf(date));
            pstmt.setString(3, newStatus);
            pstmt.setString(4, newStatus);
            
            int rowsAffected = pstmt.executeUpdate();
            if (rowsAffected > 0) {
                workSchedule.put(date, newStatus);
                dayPanel.setBackground(newColor);
                
                // Cập nhật các phần khác
                updateWorkingDays();
                calculateSalary();
                displayWorkWeek();
            }
        } catch (SQLException ex) {
            Logger.getLogger(Employees.class.getName()).log(Level.SEVERE, null, ex);
            JOptionPane.showMessageDialog(this, "Lỗi cập nhật lịch làm việc!");
        }
    }
    
    private void updateWorkingDays() {
        workingDays.clear();
        for (Map.Entry<LocalDate, String> entry : workSchedule.entrySet()) {
            if (entry.getValue().equals("WORKING") || entry.getValue().equals("ON_TIME") || entry.getValue().equals("LATE")) {
                workingDays.add(entry.getKey());
            }
        }
    }
    
    // Hiển thị chi tiết trạng thái làm việc của 7 ngày trong tuần hiện tại
    private void displayWorkWeek() {
        // Hiển thị tuần hiện tại (thứ 2 đến chủ nhật)
        LocalDate today = LocalDate.now();
        LocalDate monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        
        // Cập nhật từng ngày với thông tin đầy đủ
        updateDayDisplay(lblMon, monday, "Thứ 2");
        updateDayDisplay(lblTue, monday.plusDays(1), "Thứ 3");
        updateDayDisplay(lblWed, monday.plusDays(2), "Thứ 4");
        updateDayDisplay(lblThu, monday.plusDays(3), "Thứ 5");
        updateDayDisplay(lblFri, monday.plusDays(4), "Thứ 6");
        updateDayDisplay(lblSat, monday.plusDays(5), "Thứ 7");
        updateDayDisplay(lblSun, monday.plusDays(6), "Chủ nhật");
    }
    
    private void updateDayDisplay(JLabel label, LocalDate date, String dayName) {
        String dateStr = date.format(dayMonthFormatter);
        String status = workSchedule.get(date);
        
        String statusText;
        Color color;
        
        if (status == null) {
            statusText = "Chưa đăng ký";
            color = Color.GRAY;
        } else if (status.equals("WORKING") || status.equals("ON_TIME")) {
            statusText = "Đi làm ✓";
            color = new Color(0, 100, 0); // Xanh đậm
        } else if (status.equals("LATE")) {
            statusText = "Đi làm trễ ⚠";
            color = new Color(255, 140, 0); // Cam
        } else {
            statusText = "Nghỉ ✗";
            color = Color.RED;
        }
        
        label.setText(dayName + " (" + dateStr + "): " + statusText);
        label.setForeground(color);
    }
    
    // Tính toán lương dựa trên số ngày làm việc
    private void calculateSalary() {
        int workingDaysCount = workingDays.size();
        double totalSalary = workingDaysCount * DAILY_SALARY;
        
        lblWorkingDays.setText("Số ngày đi làm: " + workingDaysCount);
        lblDailySalary.setText("Lương/ngày: " + String.format("%,.0f", DAILY_SALARY) + " đ");
        lblTotalSalary.setText("Tổng lương: " + String.format("%,.0f", totalSalary) + " đ");
        
        // Đổi màu cho tổng lương nếu có giá trị
        if (totalSalary > 0) {
            lblTotalSalary.setForeground(new Color(0, 100, 0)); // Xanh đậm
        } else {
            lblTotalSalary.setForeground(Color.BLACK);
        }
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
    
    private void updateMonthLabel() {
        String monthName = currentMonth.getMonth().getDisplayName(TextStyle.FULL, new Locale("vi"));
        lblCurrentMonth.setText("Tháng " + monthName + " " + currentMonth.getYear());
    }
    
    // Vẽ lịch chấm công (chỉ xem) ở tab Lương
    private void drawSalaryCalendar() {
        if (pnlSalaryCalendar == null) return;
        pnlSalaryCalendar.removeAll();
        
        // Hiển thị lịch cho tháng hiện tại (theo hệ thống) để khớp với lương
        LocalDate now = LocalDate.now();
        YearMonth yearMonth = YearMonth.from(now);
        int daysInMonth = yearMonth.lengthOfMonth();
        
        // Tiêu đề
        String monthName = yearMonth.getMonth().getDisplayName(TextStyle.FULL, new Locale("vi"));
        JLabel monthLabel = new JLabel("Bảng công tháng " + monthName + "/" + yearMonth.getYear());
        monthLabel.setBounds(10, 10, 300, 30);
        monthLabel.setFont(new java.awt.Font("Segoe UI", 1, 16));
        pnlSalaryCalendar.add(monthLabel);
        
        int startX = 10;
        int startY = 50;
        int cellWidth = 40;
        int cellHeight = 40;
        int spacing = 5;
        
        int column = 0;
        for (int day = 1; day <= daysInMonth; day++) {
            LocalDate date = LocalDate.of(yearMonth.getYear(), yearMonth.getMonthValue(), day);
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
            dayLabel.setBounds(5, 5, 30, 15);
            dayLabel.setFont(new java.awt.Font("Segoe UI", 0, 12));
            
            String status = workSchedule.get(date);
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
            pnlSalaryCalendar.add(dayPanel);
            
            column++;
            if (column > 6) {
                column = 0;
                startY += cellHeight + spacing;
            }
        }
        
        pnlSalaryCalendar.revalidate();
        pnlSalaryCalendar.repaint();
    }

    // ===================================================
    // CHỈ GIỮ LẠI 1 BỘ EVENT HANDLERS DUY NHẤT
    // XÓA CÁC PHƯƠNG THỨC TRÙNG LẶP
    // ===================================================

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jPanel1 = new javax.swing.JPanel();
        jPanel2 = new javax.swing.JPanel();
        jLabel1 = new javax.swing.JLabel();
        btnQuitClicked = new javax.swing.JButton();
        jLabel2 = new javax.swing.JLabel();
        jTabbedPane1 = new javax.swing.JTabbedPane();
        jPanel3 = new javax.swing.JPanel();
        cmbYear = new javax.swing.JComboBox<>();
        cmbMonth = new javax.swing.JComboBox<>();
        cmbDay = new javax.swing.JComboBox<>();
        txtPhone = new javax.swing.JTextField();
        txtPhone.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyTyped(java.awt.event.KeyEvent evt) {
                char c = evt.getKeyChar();
                if (!Character.isDigit(c) && c != '\b') {
                    evt.consume();
                } else if (Character.isDigit(c) && txtPhone.getText().length() >= 10) {
                    evt.consume();
                }
            }
        });
        jLabel19 = new javax.swing.JLabel();
        jLabel18 = new javax.swing.JLabel();
        btnUpdate = new javax.swing.JButton();
        txtDepartment = new javax.swing.JTextField();
        jLabel10 = new javax.swing.JLabel();
        txtAddress = new javax.swing.JTextField();
        rdoMale = new JRadioButton("Nam");
        rdoFemale = new JRadioButton("Nữ");
        bgGender = new ButtonGroup();
        bgGender.add(rdoMale);
        bgGender.add(rdoFemale);
        txtHometown = new javax.swing.JTextField();
        txtEmail = new javax.swing.JTextField();
        txtFullName = new javax.swing.JTextField();
        jLabel9 = new javax.swing.JLabel();
        jLabel8 = new javax.swing.JLabel();
        jLabel7 = new javax.swing.JLabel();
        jLabel6 = new javax.swing.JLabel();
        jLabel5 = new javax.swing.JLabel();
        jLabel4 = new javax.swing.JLabel();
        txtEmployeeID = new javax.swing.JTextField();
        jLabel20 = new javax.swing.JLabel();
        btnUpload = new javax.swing.JButton();
        jPanel27 = new javax.swing.JPanel();
        lblImage = new javax.swing.JLabel();
        jPanel4 = new javax.swing.JPanel();
        jTabbedPane2 = new javax.swing.JTabbedPane();
        jPanel6 = new javax.swing.JPanel();
        jScrollPane1 = new javax.swing.JScrollPane();
        pnlCalendar = new javax.swing.JPanel();
        btnPrevMonth = new javax.swing.JButton();
        btnNextMonth = new javax.swing.JButton();
        jLabel21 = new javax.swing.JLabel();
        lblCurrentMonth = new javax.swing.JLabel();
        btnToday = new javax.swing.JButton();
        jPanel5 = new javax.swing.JPanel();
        lblMon = new javax.swing.JLabel();
        lblTue = new javax.swing.JLabel();
        lblWed = new javax.swing.JLabel();
        lblThu = new javax.swing.JLabel();
        lblFri = new javax.swing.JLabel();
        lblSat = new javax.swing.JLabel();
        lblSun = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        jLabel23 = new javax.swing.JLabel();
        jPanel7 = new javax.swing.JPanel();
        jLabel22 = new javax.swing.JLabel();
        lblWorkingDays = new javax.swing.JLabel();
        lblDailySalary = new javax.swing.JLabel();
        lblTotalSalary = new javax.swing.JLabel();
        pnlSalaryCalendar = new javax.swing.JPanel();

        pnlSalaryCalendar.setBackground(new java.awt.Color(255, 255, 255));
        pnlSalaryCalendar.setLayout(null);

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setTitle("Employee");

        jPanel1.setBackground(new java.awt.Color(255, 204, 204));

        jPanel2.setBackground(new java.awt.Color(255, 153, 255));

        jLabel1.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel1.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel1.setText("MENU NHÂN VIÊN");

        btnQuitClicked.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Resources/quit.png"))); // NOI18N
        btnQuitClicked.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        btnQuitClicked.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnQuitClickedActionPerformed(evt);
            }
        });

        jLabel2.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel2.setText("Thoát:");

        javax.swing.GroupLayout jPanel2Layout = new javax.swing.GroupLayout(jPanel2);
        jPanel2.setLayout(jPanel2Layout);
        jPanel2Layout.setHorizontalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addComponent(jLabel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jLabel2, javax.swing.GroupLayout.PREFERRED_SIZE, 55, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(btnQuitClicked, javax.swing.GroupLayout.PREFERRED_SIZE, 39, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap())
        );
        jPanel2Layout.setVerticalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(btnQuitClicked, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(jLabel2, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );

        jTabbedPane1.setTabPlacement(javax.swing.JTabbedPane.LEFT);

        jLabel19.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        jLabel19.setText("Số điện thoại :");

        jLabel18.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        jLabel18.setText("Ngày sinh:");

        btnUpdate.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnUpdate.setText("Cập nhật");
        btnUpdate.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnUpdateActionPerformed(evt);
            }
        });

        txtDepartment.setEditable(false);
        txtDepartment.setBackground(new java.awt.Color(204, 204, 204));

        jLabel10.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        jLabel10.setText("Phòng ban :");

        txtEmail.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                txtEmailActionPerformed(evt);
            }
        });

        txtFullName.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                txtFullNameActionPerformed(evt);
            }
        });

        jLabel9.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        jLabel9.setText("Địa chỉ :");

        jLabel8.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        jLabel8.setText("Giới tính :");

        jLabel7.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        jLabel7.setText("Quê quán :");

        jLabel6.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        jLabel6.setText("Email :");

        jLabel5.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        jLabel5.setText("Họ và tên :");

        txtEmployeeID.setEditable(false);
        txtEmployeeID.setBackground(new java.awt.Color(204, 204, 204));

        jLabel20.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        jLabel20.setText("Mã NV:");

        btnUpload.setText("Upload ảnh...");
        btnUpload.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnUploadActionPerformed(evt);
            }
        });

        jPanel27.setBackground(new java.awt.Color(204, 204, 204));
        jPanel27.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(0, 204, 0), 2, true));

        lblImage.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);

        javax.swing.GroupLayout jPanel27Layout = new javax.swing.GroupLayout(jPanel27);
        jPanel27.setLayout(jPanel27Layout);
        jPanel27Layout.setHorizontalGroup(
            jPanel27Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(lblImage, javax.swing.GroupLayout.DEFAULT_SIZE, 121, Short.MAX_VALUE)
        );
        jPanel27Layout.setVerticalGroup(
            jPanel27Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(lblImage, javax.swing.GroupLayout.DEFAULT_SIZE, 121, Short.MAX_VALUE)
        );

        javax.swing.GroupLayout jPanel3Layout = new javax.swing.GroupLayout(jPanel3);
        jPanel3.setLayout(jPanel3Layout);
        jPanel3Layout.setHorizontalGroup(
            jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel3Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel3Layout.createSequentialGroup()
                        .addComponent(jLabel20)
                        .addGap(18, 18, 18)
                        .addComponent(txtEmployeeID, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(jPanel3Layout.createSequentialGroup()
                        .addComponent(jLabel5)
                        .addGap(18, 18, 18)
                        .addComponent(txtFullName, javax.swing.GroupLayout.PREFERRED_SIZE, 250, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(jPanel3Layout.createSequentialGroup()
                        .addComponent(jLabel6)
                        .addGap(18, 18, 18)
                        .addComponent(txtEmail, javax.swing.GroupLayout.PREFERRED_SIZE, 250, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(jPanel3Layout.createSequentialGroup()
                        .addComponent(jLabel7)
                        .addGap(18, 18, 18)
                        .addComponent(txtHometown, javax.swing.GroupLayout.PREFERRED_SIZE, 250, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(jPanel3Layout.createSequentialGroup()
                        .addComponent(jLabel8)
                        .addGap(18, 18, 18)
                    .addComponent(rdoMale)
                    .addGap(18, 18, 18)
                    .addComponent(rdoFemale))
                    .addGroup(jPanel3Layout.createSequentialGroup()
                        .addComponent(jLabel9)
                        .addGap(18, 18, 18)
                        .addComponent(txtAddress, javax.swing.GroupLayout.PREFERRED_SIZE, 250, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(jPanel3Layout.createSequentialGroup()
                        .addComponent(jLabel18)
                        .addGap(18, 18, 18)
                        .addComponent(cmbDay, javax.swing.GroupLayout.PREFERRED_SIZE, 60, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(cmbMonth, javax.swing.GroupLayout.PREFERRED_SIZE, 60, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(cmbYear, javax.swing.GroupLayout.PREFERRED_SIZE, 80, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(jPanel3Layout.createSequentialGroup()
                        .addComponent(jLabel19)
                        .addGap(18, 18, 18)
                        .addComponent(txtPhone, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(jPanel3Layout.createSequentialGroup()
                        .addComponent(jLabel10)
                        .addGap(18, 18, 18)
                        .addComponent(txtDepartment, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(jPanel3Layout.createSequentialGroup()
                        .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(btnUpdate)
                            .addComponent(btnUpload))
                        .addGap(18, 18, 18)
                        .addComponent(jPanel27, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addContainerGap(241, Short.MAX_VALUE))
        );
        jPanel3Layout.setVerticalGroup(
            jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel3Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel20)
                    .addComponent(txtEmployeeID, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel5)
                    .addComponent(txtFullName, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel6)
                    .addComponent(txtEmail, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel7)
                    .addComponent(txtHometown, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel8)
                .addComponent(rdoMale)
                .addComponent(rdoFemale))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel9)
                    .addComponent(txtAddress, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel18)
                    .addComponent(cmbDay, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(cmbMonth, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(cmbYear, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel19)
                    .addComponent(txtPhone, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel10)
                    .addComponent(txtDepartment, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel3Layout.createSequentialGroup()
                        .addComponent(btnUpload)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(btnUpdate))
                    .addComponent(jPanel27, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addContainerGap(50, Short.MAX_VALUE))
        );

        jTabbedPane1.addTab("Thông tin cá nhân", jPanel3);

        pnlCalendar.setLayout(null);

        jScrollPane1.setViewportView(pnlCalendar);

        btnPrevMonth.setText("< Tháng trước");
        btnPrevMonth.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnPrevMonthActionPerformed(evt);
            }
        });

        btnNextMonth.setText("Tháng sau >");
        btnNextMonth.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnNextMonthActionPerformed(evt);
            }
        });

        jLabel21.setText("Click vào ngày để chọn Đi làm (xanh),Đi làm trễ (vàng),Nghỉ (đỏ)");

        lblCurrentMonth.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblCurrentMonth.setForeground(new java.awt.Color(51, 51, 255));
        lblCurrentMonth.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);

        btnToday.setText("Hôm nay");
        btnToday.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnTodayActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout jPanel6Layout = new javax.swing.GroupLayout(jPanel6);
        jPanel6.setLayout(jPanel6Layout);
        jPanel6Layout.setHorizontalGroup(
            jPanel6Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel6Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel6Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 740, Short.MAX_VALUE)
                    .addGroup(jPanel6Layout.createSequentialGroup()
                        .addComponent(btnPrevMonth)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jLabel21)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(btnToday)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnNextMonth))
                    .addComponent(lblCurrentMonth, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );
        jPanel6Layout.setVerticalGroup(
            jPanel6Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel6Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblCurrentMonth)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel6Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnPrevMonth)
                    .addComponent(btnNextMonth)
                    .addComponent(jLabel21)
                    .addComponent(btnToday))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 306, Short.MAX_VALUE)
                .addContainerGap())
        );

        jTabbedPane2.addTab("Đăng ký lịch", jPanel6);

        lblMon.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblMon.setText("Thứ 2: Chưa đăng ký");

        lblTue.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblTue.setText("Thứ 3: Chưa đăng ký");

        lblWed.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblWed.setText("Thứ 4: Chưa đăng ký");

        lblThu.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblThu.setText("Thứ 5: Chưa đăng ký");

        lblFri.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblFri.setText("Thứ 6: Chưa đăng ký");

        lblSat.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblSat.setText("Thứ 7: Chưa đăng ký");

        lblSun.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblSun.setText("Chủ nhật: Chưa đăng ký");

        jLabel3.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        jLabel3.setText("LỊCH LÀM VIỆC TUẦN NÀY");

        jLabel23.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel23.setForeground(new java.awt.Color(102, 102, 102));
        jLabel23.setText("(Từ thứ 2 đến chủ nhật của tuần hiện tại)");

        javax.swing.GroupLayout jPanel5Layout = new javax.swing.GroupLayout(jPanel5);
        jPanel5.setLayout(jPanel5Layout);
        jPanel5Layout.setHorizontalGroup(
            jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel5Layout.createSequentialGroup()
                .addGroup(jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel5Layout.createSequentialGroup()
                        .addGap(20, 20, 20)
                        .addGroup(jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(lblMon)
                            .addComponent(lblTue)
                            .addComponent(lblWed)
                            .addComponent(lblThu)
                            .addComponent(lblFri)
                            .addComponent(lblSat)
                            .addComponent(lblSun)))
                    .addGroup(jPanel5Layout.createSequentialGroup()
                        .addGap(69, 69, 69)
                        .addComponent(jLabel3))
                    .addGroup(jPanel5Layout.createSequentialGroup()
                        .addGap(50, 50, 50)
                        .addComponent(jLabel23)))
                .addContainerGap(491, Short.MAX_VALUE))
        );
        jPanel5Layout.setVerticalGroup(
            jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel5Layout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addComponent(jLabel3)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jLabel23)
                .addGap(18, 18, 18)
                .addComponent(lblMon)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(lblTue)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(lblWed)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(lblThu)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(lblFri)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(lblSat)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(lblSun)
                .addContainerGap(121, Short.MAX_VALUE))
        );

        jTabbedPane2.addTab("Xem lịch làm việc", jPanel5);

        javax.swing.GroupLayout jPanel4Layout = new javax.swing.GroupLayout(jPanel4);
        jPanel4.setLayout(jPanel4Layout);
        jPanel4Layout.setHorizontalGroup(
            jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel4Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jTabbedPane2, javax.swing.GroupLayout.DEFAULT_SIZE, 758, Short.MAX_VALUE)
                .addContainerGap())
        );
        jPanel4Layout.setVerticalGroup(
            jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel4Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jTabbedPane2)
                .addContainerGap())
        );

        jTabbedPane1.addTab("Lịch làm việc", jPanel4);

        jLabel22.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        jLabel22.setText("THÔNG TIN LƯƠNG");

        lblWorkingDays.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblWorkingDays.setText("Số ngày đi làm: 0");

        lblDailySalary.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblDailySalary.setText("Lương/ngày: 180,000 đ");

        lblTotalSalary.setFont(new java.awt.Font("Segoe UI", 1, 16)); // NOI18N
        lblTotalSalary.setText("Tổng lương: 0 đ");

        javax.swing.GroupLayout jPanel7Layout = new javax.swing.GroupLayout(jPanel7);
        jPanel7.setLayout(jPanel7Layout);
        jPanel7Layout.setHorizontalGroup(
            jPanel7Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel7Layout.createSequentialGroup()
                .addGroup(jPanel7Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel7Layout.createSequentialGroup()
                        .addGap(69, 69, 69)
                        .addComponent(jLabel22))
                    .addGroup(jPanel7Layout.createSequentialGroup()
                        .addGap(50, 50, 50)
                        .addGroup(jPanel7Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(lblWorkingDays)
                            .addComponent(lblDailySalary)
                            .addComponent(lblTotalSalary))))
                .addComponent(pnlSalaryCalendar, javax.swing.GroupLayout.PREFERRED_SIZE, 400, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(50, 50, 50))
        );
        jPanel7Layout.setVerticalGroup(
            jPanel7Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel7Layout.createSequentialGroup()
                .addGap(50, 50, 50)
                .addGroup(jPanel7Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel7Layout.createSequentialGroup()
                        .addComponent(jLabel22)
                        .addGap(30, 30, 30)
                        .addComponent(lblWorkingDays)
                        .addGap(20, 20, 20)
                        .addComponent(lblDailySalary)
                        .addGap(20, 20, 20)
                        .addComponent(lblTotalSalary))
                    .addComponent(pnlSalaryCalendar, javax.swing.GroupLayout.PREFERRED_SIZE, 350, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addContainerGap(50, Short.MAX_VALUE))
        );

        jTabbedPane1.addTab("Chấm công, lương", jPanel7);

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel1Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jTabbedPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 879, Short.MAX_VALUE)
                    .addComponent(jPanel2, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jPanel2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jTabbedPane1)
                .addContainerGap())
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents


    private void btnQuitClickedActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnQuitClickedActionPerformed
        int choice = JOptionPane.showConfirmDialog(this, "Bạn có muốn thoát?", "Xác nhận thoát", JOptionPane.YES_NO_OPTION);
        if (choice == JOptionPane.YES_OPTION) {
            DatabaseConnection.closeConnection();
            this.dispose();
            new Login().setVisible(true);
        } else {
            return;
        }
    }//GEN-LAST:event_btnQuitClickedActionPerformed

    private void txtEmailActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtEmailActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_txtEmailActionPerformed

    private void txtFullNameActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtFullNameActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_txtFullNameActionPerformed

    private void btnPrevMonthActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnPrevMonthActionPerformed
        currentMonth = currentMonth.minusMonths(1);
        updateWorkCalendar();
    }//GEN-LAST:event_btnPrevMonthActionPerformed

    private void btnNextMonthActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnNextMonthActionPerformed
        currentMonth = currentMonth.plusMonths(1);
        updateWorkCalendar();
    }//GEN-LAST:event_btnNextMonthActionPerformed

    private void btnUpdateActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnUpdateActionPerformed
        // Validate ngày sinh
        if (cmbDay.getSelectedIndex() == -1 || cmbMonth.getSelectedIndex() == -1 || cmbYear.getSelectedIndex() == -1) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn đầy đủ ngày sinh!", "Lỗi", JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        // Cập nhật thông tin nhân viên
        String dob = cmbDay.getSelectedItem() + "/" + cmbMonth.getSelectedItem() + "/" + cmbYear.getSelectedItem();
        
        String query = "UPDATE employee SET full_name = ?, date_of_birth = ?, gender = ?, " +
                      "hometown = ?, phone_number = ?, email = ?, address = ? WHERE id = ?";
        
        try (PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setString(1, txtFullName.getText());
            pstmt.setDate(2, parseDate(dob));
            pstmt.setString(3, rdoMale.isSelected() ? "Nam" : "Nữ");
            pstmt.setString(4, txtHometown.getText());
            pstmt.setString(5, txtPhone.getText());
            pstmt.setString(6, txtEmail.getText());
            pstmt.setString(7, txtAddress.getText());
            pstmt.setInt(8, employeeId);
            
            int rowsAffected = pstmt.executeUpdate();
            if (rowsAffected > 0) {
                JOptionPane.showMessageDialog(this, "Cập nhật thông tin thành công!");
                loadEmployeeData(); // Reload data
            }
        } catch (SQLException ex) {
            Logger.getLogger(Employees.class.getName()).log(Level.SEVERE, null, ex);
            JOptionPane.showMessageDialog(this, "Lỗi cập nhật thông tin: " + ex.getMessage());
        }
    }//GEN-LAST:event_btnUpdateActionPerformed

    private void btnUploadActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnUploadActionPerformed
        JFileChooser fileChooser = new JFileChooser();
        FileNameExtensionFilter filter = new FileNameExtensionFilter("Image files", "jpg", "jpeg", "png", "gif");
        fileChooser.setFileFilter(filter);
        int returnValue = fileChooser.showOpenDialog(null);
        if (returnValue == JFileChooser.APPROVE_OPTION) {
            File selectedFile = fileChooser.getSelectedFile();
            ImageIcon imageIcon = new ImageIcon(selectedFile.getAbsolutePath());
            Image image = imageIcon.getImage().getScaledInstance(lblImage.getWidth(), lblImage.getHeight(), Image.SCALE_SMOOTH);
            lblImage.setIcon(new ImageIcon(image));
            try {
                saveImage(selectedFile);
                checkImg = true;
                
                // Cập nhật đường dẫn ảnh trong database
                String imagePath = "ImgEmployee\\\\" + getFileName;
                String query = "UPDATE employee SET image_path = ? WHERE id = ?";
                
                try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                    pstmt.setString(1, imagePath);
                    pstmt.setInt(2, employeeId);
                    pstmt.executeUpdate();
                }
                
                JOptionPane.showMessageDialog(this, "Upload ảnh thành công!");
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Lỗi khi lưu ảnh!");
            } catch (SQLException ex) {
                Logger.getLogger(Employees.class.getName()).log(Level.SEVERE, null, ex);
                JOptionPane.showMessageDialog(this, "Lỗi cập nhật ảnh trong database!");
            }
        } else {
            checkImg = false;
        }
    }//GEN-LAST:event_btnUploadActionPerformed

    private void btnTodayActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnTodayActionPerformed
        currentMonth = LocalDate.now();
        updateWorkCalendar();
        displayWorkWeek();
    }//GEN-LAST:event_btnTodayActionPerformed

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
            java.util.logging.Logger.getLogger(Employees.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        } catch (InstantiationException ex) {
            java.util.logging.Logger.getLogger(Employees.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        } catch (IllegalAccessException ex) {
            java.util.logging.Logger.getLogger(Employees.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        } catch (javax.swing.UnsupportedLookAndFeelException ex) {
            java.util.logging.Logger.getLogger(Employees.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(new Runnable() {
            public void run() {
                // Chạy Login thay vì Employees trực tiếp
                new View.Login().setVisible(true);
            }
        });
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnNextMonth;
    private javax.swing.JButton btnPrevMonth;
    private javax.swing.JButton btnQuitClicked;
    private javax.swing.JButton btnToday;
    private javax.swing.JButton btnUpdate;
    private javax.swing.JButton btnUpload;
    private javax.swing.JComboBox<String> cmbDay;
    private javax.swing.JComboBox<String> cmbMonth;
    private javax.swing.JComboBox<String> cmbYear;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel10;
    private javax.swing.JLabel jLabel18;
    private javax.swing.JLabel jLabel19;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel20;
    private javax.swing.JLabel jLabel21;
    private javax.swing.JLabel jLabel22;
    private javax.swing.JLabel jLabel23;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel6;
    private javax.swing.JLabel jLabel7;
    private javax.swing.JLabel jLabel8;
    private javax.swing.JLabel jLabel9;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JPanel jPanel2;
    private javax.swing.JPanel jPanel3;
    private javax.swing.JPanel jPanel4;
    private javax.swing.JPanel jPanel5;
    private javax.swing.JPanel jPanel6;
    private javax.swing.JPanel jPanel7;
    private javax.swing.JPanel jPanel27;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JTabbedPane jTabbedPane1;
    private javax.swing.JTabbedPane jTabbedPane2;
    private javax.swing.JLabel lblCurrentMonth;
    private javax.swing.JLabel lblDailySalary;
    private javax.swing.JLabel lblFri;
    private javax.swing.JLabel lblImage;
    private javax.swing.JLabel lblMon;
    private javax.swing.JLabel lblSat;
    private javax.swing.JLabel lblSun;
    private javax.swing.JLabel lblThu;
    private javax.swing.JLabel lblTotalSalary;
    private javax.swing.JLabel lblTue;
    private javax.swing.JLabel lblWed;
    private javax.swing.JLabel lblWorkingDays;
    private javax.swing.JPanel pnlCalendar;
    private javax.swing.JPanel pnlSalaryCalendar;
    private javax.swing.JTextField txtAddress;
    private javax.swing.JTextField txtDepartment;
    private javax.swing.JTextField txtEmail;
    private javax.swing.JTextField txtEmployeeID;
    private javax.swing.JTextField txtFullName;
    private javax.swing.JRadioButton rdoMale;
    private javax.swing.JRadioButton rdoFemale;
    private javax.swing.ButtonGroup bgGender;
    private javax.swing.JTextField txtHometown;
    private javax.swing.JTextField txtPhone;
    // End of variables declaration//GEN-END:variables
}