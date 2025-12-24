package Controller;

import javax.swing.JOptionPane;
import java.sql.*;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Lớp quản lý kết nối đến cơ sở dữ liệu MySQL
 */
public class DatabaseConnection {
    // Thông tin cấu hình database
    private static final String URL = "jdbc:mysql://localhost:3306/quanly_nhansu";
    private static final String USER = "root";
    private static final String PASSWORD = "root"; // Thay đổi password của bạn
    
    private static Connection connection = null;
    
    // Phương thức lấy kết nối (Singleton pattern đơn giản)
    public static Connection getConnection() {
        if (connection == null) {
            try {
                Class.forName("com.mysql.cj.jdbc.Driver");
                connection = DriverManager.getConnection(URL, USER, PASSWORD);
                System.out.println("Kết nối database thành công!");
            } catch (ClassNotFoundException | SQLException ex) {
                Logger.getLogger(DatabaseConnection.class.getName()).log(Level.SEVERE, null, ex);
                System.out.println("Lỗi kết nối database: " + ex.getMessage());
                JOptionPane.showMessageDialog(null, "Lỗi kết nối database: " + ex.getMessage());
            }
        }
        return connection;
    }
    
    // Đóng kết nối để giải phóng tài nguyên
    public static void closeConnection() {
        if (connection != null) {
            try {
                connection.close();
                connection = null;
            } catch (SQLException ex) {
                Logger.getLogger(DatabaseConnection.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }
    
    // Các phương thức tiện ích để đóng ResultSet, Statement tránh rò rỉ bộ nhớ
    public static void closeResultSet(ResultSet rs) {
        if (rs != null) {
            try {
                rs.close();
            } catch (SQLException ex) {
                Logger.getLogger(DatabaseConnection.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }
    
    public static void closeStatement(Statement stmt) {
        if (stmt != null) {
            try {
                stmt.close();
            } catch (SQLException ex) {
                Logger.getLogger(DatabaseConnection.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }
    
    public static void closePreparedStatement(PreparedStatement pstmt) {
        if (pstmt != null) {
            try {
                pstmt.close();
            } catch (SQLException ex) {
                Logger.getLogger(DatabaseConnection.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }
}