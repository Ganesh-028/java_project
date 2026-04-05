import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.sql.*;
import java.io.PrintWriter;

// ============== DATABASE CONNECTION CLASS ==============
class DatabaseConnection {
    private static final String JDBC_DRIVER = "com.mysql.cj.jdbc.Driver";
    private static final String DB_URL = "jdbc:mysql://localhost:3306/studentdb";
    private static final String DB_USER = "root";
    private static final String DB_PASS = "root123";  // Change this to your MySQL password
    private static Connection connection;

    static {
        try {
            Class.forName(JDBC_DRIVER);
            connection = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
            initializeDatabase();
        } catch (ClassNotFoundException e) {
            JOptionPane.showMessageDialog(null, "JDBC Driver not found: " + e.getMessage());
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(null, "Database connection failed: " + e.getMessage());
        }
    }

    public static Connection getConnection() {
        return connection;
    }

    private static void initializeDatabase() throws SQLException {
        Statement stmt = connection.createStatement();
        
        // Create students table
        String createStudentsTable = "CREATE TABLE IF NOT EXISTS students (" +
                "id INT AUTO_INCREMENT PRIMARY KEY," +
                "username VARCHAR(50) UNIQUE NOT NULL," +
                "password VARCHAR(100) NOT NULL)";
        
        // Create courses table
        String createCoursesTable = "CREATE TABLE IF NOT EXISTS courses (" +
                "id INT AUTO_INCREMENT PRIMARY KEY," +
                "course_name VARCHAR(100) UNIQUE NOT NULL)";
        
        // Create faculty table
        String createFacultyTable = "CREATE TABLE IF NOT EXISTS faculty (" +
                "id INT AUTO_INCREMENT PRIMARY KEY," +
                "username VARCHAR(50) UNIQUE NOT NULL," +
                "password VARCHAR(100) NOT NULL)";
        
        // Create student_courses junction table
        String createStudentCoursesTable = "CREATE TABLE IF NOT EXISTS student_courses (" +
                "id INT AUTO_INCREMENT PRIMARY KEY," +
                "student_id INT NOT NULL," +
                "course_id INT NOT NULL," +
                "FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE," +
                "FOREIGN KEY (course_id) REFERENCES courses(id) ON DELETE CASCADE," +
                "UNIQUE KEY unique_enrollment (student_id, course_id))";
        
        // Create faculty_courses junction table
        String createFacultyCoursesTable = "CREATE TABLE IF NOT EXISTS faculty_courses (" +
                "id INT AUTO_INCREMENT PRIMARY KEY," +
                "faculty_id INT NOT NULL," +
                "course_id INT NOT NULL," +
                "FOREIGN KEY (faculty_id) REFERENCES faculty(id) ON DELETE CASCADE," +
                "FOREIGN KEY (course_id) REFERENCES courses(id) ON DELETE CASCADE," +
                "UNIQUE KEY unique_faculty_course (faculty_id, course_id))";
        
        try {
            stmt.executeUpdate(createStudentsTable);
            stmt.executeUpdate(createCoursesTable);
            stmt.executeUpdate(createFacultyTable);
            stmt.executeUpdate(createStudentCoursesTable);
            stmt.executeUpdate(createFacultyCoursesTable);
            stmt.close();
        } catch (SQLException e) {
            System.out.println("Tables already exist or error: " + e.getMessage());
        }
    }

    public static void closeConnection() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}

public class StudentCourseSystem {

    static Map<String, String> students = new HashMap<>();
    static Map<String, ArrayList<String>> studentCourses = new HashMap<>();
    static ArrayList<String> courses = new ArrayList<>();

    static final String ADMIN_USER = "admin";
    static final String ADMIN_PASS = "admin123";

    public static void main(String[] args) {
        try {
            SwingUtilities.invokeLater(() -> new LoginFrame());
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, "Error starting application: " + e.getMessage());
        } finally {
            Runtime.getRuntime().addShutdownHook(new Thread(() -> DatabaseConnection.closeConnection()));
        }
    }

    // ============== DATABASE UTILITY METHODS ==============
    public static boolean authenticateStudent(String username, String password) {
        if (DatabaseConnection.getConnection() == null) return false;
        try {
            String query = "SELECT * FROM students WHERE username = ? AND password = ?";
            PreparedStatement pstmt = DatabaseConnection.getConnection().prepareStatement(query);
            pstmt.setString(1, username);
            pstmt.setString(2, password);
            
            ResultSet rs = pstmt.executeQuery();
            boolean exists = rs.next();
            rs.close();
            pstmt.close();
            return exists;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public static boolean registerStudent(String username, String password) {
        if (DatabaseConnection.getConnection() == null) return false;
        try {
            String query = "INSERT INTO students (username, password) VALUES (?, ?)";
            PreparedStatement pstmt = DatabaseConnection.getConnection().prepareStatement(query);
            pstmt.setString(1, username);
            pstmt.setString(2, password);
            
            pstmt.executeUpdate();
            pstmt.close();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public static ArrayList<String> getAllCourses() {
        ArrayList<String> courseList = new ArrayList<>();
        if (DatabaseConnection.getConnection() == null) return courseList;
        try {
            String query = "SELECT course_name FROM courses";
            PreparedStatement pstmt = DatabaseConnection.getConnection().prepareStatement(query);
            
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                courseList.add(rs.getString("course_name"));
            }
            rs.close();
            pstmt.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return courseList;
    }

    public static ArrayList<String> getStudentCourses(String username) {
        ArrayList<String> courseList = new ArrayList<>();
        if (DatabaseConnection.getConnection() == null) return courseList;
        try {
            String query = "SELECT c.course_name FROM courses c " +
                    "JOIN student_courses sc ON c.id = sc.course_id " +
                    "JOIN students s ON s.id = sc.student_id " +
                    "WHERE s.username = ?";
            PreparedStatement pstmt = DatabaseConnection.getConnection().prepareStatement(query);
            pstmt.setString(1, username);
            
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                courseList.add(rs.getString("course_name"));
            }
            rs.close();
            pstmt.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return courseList;
    }

    public static boolean registerCourseForStudent(String username, String courseName) {
        if (DatabaseConnection.getConnection() == null) return false;
        try {
            String query = "INSERT INTO student_courses (student_id, course_id) " +
                    "SELECT s.id, c.id FROM students s, courses c " +
                    "WHERE s.username = ? AND c.course_name = ?";
            PreparedStatement pstmt = DatabaseConnection.getConnection().prepareStatement(query);
            pstmt.setString(1, username);
            pstmt.setString(2, courseName);
            
            pstmt.executeUpdate();
            pstmt.close();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public static boolean addCourse(String courseName) {
        if (DatabaseConnection.getConnection() == null) return false;
        try {
            String query = "INSERT INTO courses (course_name) VALUES (?)";
            PreparedStatement pstmt = DatabaseConnection.getConnection().prepareStatement(query);
            pstmt.setString(1, courseName);
            
            pstmt.executeUpdate();
            pstmt.close();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public static boolean deleteCourse(String courseName) {
        if (DatabaseConnection.getConnection() == null) return false;
        try {
            String query = "DELETE FROM courses WHERE course_name = ?";
            PreparedStatement pstmt = DatabaseConnection.getConnection().prepareStatement(query);
            pstmt.setString(1, courseName);
            
            pstmt.executeUpdate();
            pstmt.close();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public static Map<String, ArrayList<String>> getAllStudentsWithCourses() {
        Map<String, ArrayList<String>> result = new HashMap<>();
        if (DatabaseConnection.getConnection() == null) return result;
        try {
            String query = "SELECT DISTINCT s.username FROM students s";
            PreparedStatement pstmt = DatabaseConnection.getConnection().prepareStatement(query);
            
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                String username = rs.getString("username");
                result.put(username, getStudentCourses(username));
            }
            rs.close();
            pstmt.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return result;
    }

    // ============== FACULTY METHODS ==============
    public static boolean authenticateFaculty(String username, String password) {
        if (DatabaseConnection.getConnection() == null) return false;
        try {
            String query = "SELECT * FROM faculty WHERE username = ? AND password = ?";
            PreparedStatement pstmt = DatabaseConnection.getConnection().prepareStatement(query);
            pstmt.setString(1, username);
            pstmt.setString(2, password);
            
            ResultSet rs = pstmt.executeQuery();
            boolean exists = rs.next();
            rs.close();
            pstmt.close();
            return exists;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public static boolean registerFaculty(String username, String password) {
        if (DatabaseConnection.getConnection() == null) return false;
        try {
            String query = "INSERT INTO faculty (username, password) VALUES (?, ?)";
            PreparedStatement pstmt = DatabaseConnection.getConnection().prepareStatement(query);
            pstmt.setString(1, username);
            pstmt.setString(2, password);
            
            pstmt.executeUpdate();
            pstmt.close();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public static ArrayList<String> getFacultyCourses(String facultyUsername) {
        ArrayList<String> courseList = new ArrayList<>();
        if (DatabaseConnection.getConnection() == null) return courseList;
        try {
            String query = "SELECT c.course_name FROM courses c " +
                    "JOIN faculty_courses fc ON c.id = fc.course_id " +
                    "JOIN faculty f ON f.id = fc.faculty_id " +
                    "WHERE f.username = ?";
            PreparedStatement pstmt = DatabaseConnection.getConnection().prepareStatement(query);
            pstmt.setString(1, facultyUsername);
            
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                courseList.add(rs.getString("course_name"));
            }
            rs.close();
            pstmt.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return courseList;
    }

    public static ArrayList<String> getStudentsInCourse(String courseName) {
        ArrayList<String> studentList = new ArrayList<>();
        if (DatabaseConnection.getConnection() == null) return studentList;
        try {
            String query = "SELECT s.username FROM students s " +
                    "JOIN student_courses sc ON s.id = sc.student_id " +
                    "JOIN courses c ON c.id = sc.course_id " +
                    "WHERE c.course_name = ?";
            PreparedStatement pstmt = DatabaseConnection.getConnection().prepareStatement(query);
            pstmt.setString(1, courseName);
            
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                studentList.add(rs.getString("username"));
            }
            rs.close();
            pstmt.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return studentList;
    }

    public static boolean assignCourseToFaculty(String facultyUsername, String courseName) {
        if (DatabaseConnection.getConnection() == null) return false;
        try {
            String query = "INSERT INTO faculty_courses (faculty_id, course_id) " +
                    "SELECT f.id, c.id FROM faculty f, courses c " +
                    "WHERE f.username = ? AND c.course_name = ?";
            PreparedStatement pstmt = DatabaseConnection.getConnection().prepareStatement(query);
            pstmt.setString(1, facultyUsername);
            pstmt.setString(2, courseName);
            
            pstmt.executeUpdate();
            pstmt.close();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public static ArrayList<String> getAllStudents() {
        ArrayList<String> studentList = new ArrayList<>();
        if (DatabaseConnection.getConnection() == null) return studentList;
        try {
            String query = "SELECT username FROM students";
            PreparedStatement pstmt = DatabaseConnection.getConnection().prepareStatement(query);
            
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                studentList.add(rs.getString("username"));
            }
            rs.close();
            pstmt.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return studentList;
    }

    public static boolean removeStudentFromCourse(String studentUsername, String courseName) {
        if (DatabaseConnection.getConnection() == null) return false;
        try {
            String query = "DELETE FROM student_courses WHERE student_id IN " +
                    "(SELECT s.id FROM students s WHERE s.username = ?) AND course_id IN " +
                    "(SELECT c.id FROM courses c WHERE c.course_name = ?)";
            PreparedStatement pstmt = DatabaseConnection.getConnection().prepareStatement(query);
            pstmt.setString(1, studentUsername);
            pstmt.setString(2, courseName);
            
            pstmt.executeUpdate();
            pstmt.close();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public static boolean deleteStudent(String studentUsername) {
        if (DatabaseConnection.getConnection() == null) return false;
        try {
            String query = "DELETE FROM students WHERE username = ?";
            PreparedStatement pstmt = DatabaseConnection.getConnection().prepareStatement(query);
            pstmt.setString(1, studentUsername);
            
            pstmt.executeUpdate();
            pstmt.close();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public static boolean deleteFaculty(String facultyUsername) {
        if (DatabaseConnection.getConnection() == null) return false;
        try {
            String query = "DELETE FROM faculty WHERE username = ?";
            PreparedStatement pstmt = DatabaseConnection.getConnection().prepareStatement(query);
            pstmt.setString(1, facultyUsername);
            
            pstmt.executeUpdate();
            pstmt.close();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public static ArrayList<String> getAllFaculty() {
        ArrayList<String> facultyList = new ArrayList<>();
        if (DatabaseConnection.getConnection() == null) return facultyList;
        try {
            String query = "SELECT username FROM faculty";
            PreparedStatement pstmt = DatabaseConnection.getConnection().prepareStatement(query);
            
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                facultyList.add(rs.getString("username"));
            }
            rs.close();
            pstmt.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return facultyList;
    }

    // Add a reusable Home menu to any JFrame so user can return to Login (home)
    public static void addHomeMenu(JFrame frame) {
        JMenuBar menuBar = new JMenuBar();
        JMenu nav = new JMenu("Navigation");
        JMenuItem homeItem = new JMenuItem("Home");

        homeItem.addActionListener(e -> {
            // Open the login (home) screen and close the current frame
            SwingUtilities.invokeLater(() -> new LoginFrame());
            frame.dispose();
        });

        nav.add(homeItem);
        menuBar.add(nav);
        frame.setJMenuBar(menuBar);
    }
}

// ---------------- LOGIN FRAME ----------------
class LoginFrame extends JFrame {

    JTextField userField;
    JPasswordField passField;

    LoginFrame() {
        setTitle("Login");
        setSize(420, 200);
        setLayout(new BorderLayout(8,8));
        setLocationRelativeTo(null);

        JPanel form = new JPanel(new GridLayout(2,2,6,6));
        form.add(new JLabel("Username:"));
        userField = new JTextField();
        form.add(userField);

        form.add(new JLabel("Password:"));
        passField = new JPasswordField();
        form.add(passField);

        add(form, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 6));
        JButton studentBtn = new JButton("Student");
        JButton facultyBtn = new JButton("Faculty");
        JButton adminBtn = new JButton("Admin");
        JButton registerBtn = new JButton("Register");

        buttons.add(studentBtn);
        buttons.add(facultyBtn);
        buttons.add(adminBtn);
        buttons.add(registerBtn);

        add(buttons, BorderLayout.SOUTH);

        studentBtn.addActionListener(e -> studentLogin());
        facultyBtn.addActionListener(e -> facultyLogin());
        adminBtn.addActionListener(e -> adminLogin());
        registerBtn.addActionListener(e -> new RegisterFrame());

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setVisible(true);
    }

    void studentLogin() {
        String user = userField.getText();
        String pass = new String(passField.getPassword());

        if (StudentCourseSystem.authenticateStudent(user, pass)) {
            new StudentDashboard(user);
            dispose();
        } else {
            JOptionPane.showMessageDialog(this, "Invalid Student Login");
        }
    }

    void facultyLogin() {
        String user = userField.getText();
        String pass = new String(passField.getPassword());

        if (StudentCourseSystem.authenticateFaculty(user, pass)) {
            new FacultyDashboard(user);
            dispose();
        } else {
            JOptionPane.showMessageDialog(this, "Invalid Faculty Login");
        }
    }

    void adminLogin() {
        String user = userField.getText();
        String pass = new String(passField.getPassword());

        if (user.equals(StudentCourseSystem.ADMIN_USER) &&
            pass.equals(StudentCourseSystem.ADMIN_PASS)) {

            new AdminDashboard();
            dispose();
        } else {
            JOptionPane.showMessageDialog(this, "Invalid Admin Login");
        }
    }
}

// ---------------- STUDENT REGISTRATION ----------------
class RegisterFrame extends JFrame {

    JTextField userField;
    JPasswordField passField;

    RegisterFrame() {
        setTitle("Register Student");
        setSize(320,140);
        setLayout(new BorderLayout(6,6));
        setLocationRelativeTo(null);

        JPanel form = new JPanel(new GridLayout(2,2,6,6));
        form.add(new JLabel("Username:"));
        userField = new JTextField();
        form.add(userField);

        form.add(new JLabel("Password:"));
        passField = new JPasswordField();
        form.add(passField);

        add(form, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton registerBtn = new JButton("Register");
        bottom.add(registerBtn);
        add(bottom, BorderLayout.SOUTH);

        registerBtn.addActionListener(e -> registerStudent());

        StudentCourseSystem.addHomeMenu(this);
        setVisible(true);
    }

    void registerStudent() {
        String user = userField.getText();
        String pass = new String(passField.getPassword());

        if (user.isEmpty() || pass.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Username and password cannot be empty");
            return;
        }

        if (StudentCourseSystem.registerStudent(user, pass)) {
            JOptionPane.showMessageDialog(this, "Registration Successful");
            dispose();
        } else {
            JOptionPane.showMessageDialog(this, "User already exists or registration failed");
        }
    }
}

// ---------------- STUDENT DASHBOARD ----------------
class StudentDashboard extends JFrame {

    String username;
    JTextArea area;

    StudentDashboard(String username) {
        this.username = username;
        setTitle("Dashboard - " + username);
        setSize(480,320);
        setLayout(new BorderLayout(8,8));
        setLocationRelativeTo(null);

        // Left: available courses, Right: registered courses
        DefaultListModel<String> availModel = new DefaultListModel<>();
        DefaultListModel<String> regModel = new DefaultListModel<>();

        JList<String> availList = new JList<>(availModel);
        JList<String> regList = new JList<>(regModel);

        JScrollPane leftScroll = new JScrollPane(availList);
        JScrollPane rightScroll = new JScrollPane(regList);

        JPanel center = new JPanel(new GridLayout(1,2,8,8));
        center.add(leftScroll);
        center.add(rightScroll);

        add(center, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.CENTER,8,8));
        JButton registerBtn = new JButton("Register >>");
        JButton refreshBtn = new JButton("Refresh");
        actions.add(registerBtn);
        actions.add(refreshBtn);
        add(actions, BorderLayout.SOUTH);

        area = new JTextArea(); // kept for messages if needed
        area.setVisible(false);

        // Populate lists
        Runnable loadLists = () -> {
            availModel.clear();
            regModel.clear();
            ArrayList<String> all = StudentCourseSystem.getAllCourses();
            ArrayList<String> regs = StudentCourseSystem.getStudentCourses(username);
            for (String r : regs) regModel.addElement(r);
            for (String c : all) if (!regs.contains(c)) availModel.addElement(c);
        };

        loadLists.run();

        registerBtn.addActionListener(e -> {
            String sel = availList.getSelectedValue();
            if (sel != null) {
                if (StudentCourseSystem.registerCourseForStudent(username, sel)) {
                    JOptionPane.showMessageDialog(this, "Registered: " + sel);
                    loadLists.run();
                } else {
                    JOptionPane.showMessageDialog(this, "Failed to register (maybe already registered)");
                }
            }
        });

        refreshBtn.addActionListener(e -> loadLists.run());

        StudentCourseSystem.addHomeMenu(this);
        setVisible(true);
    }

    void refreshCourses() {
        area.setText("Registered Courses:\n");
        ArrayList<String> courses = StudentCourseSystem.getStudentCourses(username);
        for(String c : courses)
            area.append(c + "\n");
    }
}

// ---------------- FACULTY DASHBOARD ----------------
class FacultyDashboard extends JFrame {

    String username;
    JTextArea infoArea;

    FacultyDashboard(String username) {
        this.username = username;
        setTitle("Faculty Dashboard - " + username);
        setSize(700, 500);
        setLayout(new BorderLayout(8, 8));
        setLocationRelativeTo(null);

        // ===== LEFT PANEL: COURSES =====
        DefaultListModel<String> courseModel = new DefaultListModel<>();
        JList<String> courseList = new JList<>(courseModel);
        JScrollPane courseScroll = new JScrollPane(courseList);
        courseScroll.setBorder(BorderFactory.createTitledBorder("Your Courses"));

        ArrayList<String> courses = StudentCourseSystem.getFacultyCourses(username);
        for (String c : courses) courseModel.addElement(c);

        // ===== MIDDLE PANEL: STUDENTS IN COURSE =====
        DefaultListModel<String> studentModel = new DefaultListModel<>();
        JList<String> studentList = new JList<>(studentModel);
        JScrollPane studentScroll = new JScrollPane(studentList);
        studentScroll.setBorder(BorderFactory.createTitledBorder("Students in Selected Course"));

        // ===== RIGHT PANEL: INFO =====
        infoArea = new JTextArea();
        infoArea.setEditable(false);
        JScrollPane infoScroll = new JScrollPane(infoArea);
        infoScroll.setBorder(BorderFactory.createTitledBorder("Information"));

        // ===== CENTER PANEL: LAYOUT =====
        JPanel center = new JPanel(new GridLayout(1, 3, 8, 8));
        center.add(courseScroll);
        center.add(studentScroll);
        center.add(infoScroll);

        add(center, BorderLayout.CENTER);

        // ===== CONTROL PANEL =====
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));
        controls.setBorder(BorderFactory.createTitledBorder("Student Management"));

        JComboBox<String> studentCombo = new JComboBox<>();
        ArrayList<String> allStudents = StudentCourseSystem.getAllStudents();
        for (String s : allStudents) studentCombo.addItem(s);

        JButton addStudent = new JButton("Add Student");
        JButton removeStudent = new JButton("Remove Student");
        JButton refresh = new JButton("Refresh");

        controls.add(new JLabel("Select Student:"));
        controls.add(studentCombo);
        controls.add(addStudent);
        controls.add(removeStudent);
        controls.add(refresh);

        add(controls, BorderLayout.NORTH);

        // ===== EVENT LISTENERS =====
        courseList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                String selectedCourse = courseList.getSelectedValue();
                if (selectedCourse != null) {
                    studentModel.clear();
                    ArrayList<String> studentsInCourse = StudentCourseSystem.getStudentsInCourse(selectedCourse);
                    for (String s : studentsInCourse) studentModel.addElement(s);
                    infoArea.setText("Course: " + selectedCourse + "\nTotal Students: " + studentsInCourse.size());
                }
            }
        });

        addStudent.addActionListener(e -> {
            String selectedCourse = courseList.getSelectedValue();
            String selectedStudent = (String) studentCombo.getSelectedItem();

            if (selectedCourse == null) {
                JOptionPane.showMessageDialog(this, "Please select a course first");
                return;
            }
            if (selectedStudent == null) {
                JOptionPane.showMessageDialog(this, "Please select a student");
                return;
            }

            if (StudentCourseSystem.registerCourseForStudent(selectedStudent, selectedCourse)) {
                JOptionPane.showMessageDialog(this, "Student added to course successfully");
                studentModel.clear();
                ArrayList<String> studentsInCourse = StudentCourseSystem.getStudentsInCourse(selectedCourse);
                for (String s : studentsInCourse) studentModel.addElement(s);
                infoArea.setText("Course: " + selectedCourse + "\nTotal Students: " + studentsInCourse.size());
            } else {
                JOptionPane.showMessageDialog(this, "Failed to add student (may already be enrolled)");
            }
        });

        removeStudent.addActionListener(e -> {
            String selectedCourse = courseList.getSelectedValue();
            String selectedStudent = studentList.getSelectedValue();

            if (selectedCourse == null) {
                JOptionPane.showMessageDialog(this, "Please select a course first");
                return;
            }
            if (selectedStudent == null) {
                JOptionPane.showMessageDialog(this, "Please select a student to remove");
                return;
            }

            if (StudentCourseSystem.removeStudentFromCourse(selectedStudent, selectedCourse)) {
                JOptionPane.showMessageDialog(this, "Student removed from course");
                studentModel.removeElement(selectedStudent);
                ArrayList<String> studentsInCourse = StudentCourseSystem.getStudentsInCourse(selectedCourse);
                infoArea.setText("Course: " + selectedCourse + "\nTotal Students: " + studentsInCourse.size());
            } else {
                JOptionPane.showMessageDialog(this, "Failed to remove student");
            }
        });

        refresh.addActionListener(e -> {
            courseModel.clear();
            ArrayList<String> updatedCourses = StudentCourseSystem.getFacultyCourses(username);
            for (String c : updatedCourses) courseModel.addElement(c);
            studentModel.clear();
        });

        StudentCourseSystem.addHomeMenu(this);
        setVisible(true);
    }
}

// ---------------- ADMIN DASHBOARD ----------------
class AdminDashboard extends JFrame {

    JTextArea area;

    AdminDashboard() {
        setTitle("Admin Dashboard");
        setSize(750, 550);
        setLayout(new BorderLayout(8,8));
        setLocationRelativeTo(null);

        // ===== COURSES PANEL =====
        DefaultListModel<String> courseModel = new DefaultListModel<>();
        JList<String> courseList = new JList<>(courseModel);
        JScrollPane listScroll = new JScrollPane(courseList);

        // load courses
        for (String c : StudentCourseSystem.getAllCourses()) courseModel.addElement(c);

        JPanel right = new JPanel(new BorderLayout(6,6));
        area = new JTextArea();
        area.setEditable(false);
        right.add(new JScrollPane(area), BorderLayout.CENTER);

        // Course controls
        JPanel courseControls = new JPanel(new FlowLayout(FlowLayout.LEFT,6,6));
        JTextField courseField = new JTextField(12);
        JButton addCourse = new JButton("Add Course");
        JButton deleteCourse = new JButton("Delete Course");
        JButton viewStudents = new JButton("View Students");
        JButton refresh = new JButton("Refresh");

        courseControls.add(courseField);
        courseControls.add(addCourse);
        courseControls.add(deleteCourse);
        courseControls.add(viewStudents);
        courseControls.add(refresh);

        // ===== STUDENTS PANEL =====
        JPanel studentPanel = new JPanel(new FlowLayout(FlowLayout.LEFT,6,6));
        studentPanel.setBorder(BorderFactory.createTitledBorder("Add New Student"));
        JTextField studentUserField = new JTextField(12);
        studentUserField.setToolTipText("Username");
        JPasswordField studentPassField = new JPasswordField(12);
        studentPassField.setToolTipText("Password");
        JButton addStudent = new JButton("Add Student");
        
        studentPanel.add(new JLabel("Username:"));
        studentPanel.add(studentUserField);
        studentPanel.add(new JLabel("Password:"));
        studentPanel.add(studentPassField);
        studentPanel.add(addStudent);

        // ===== REMOVE STUDENT PANEL =====
        JPanel removeStudentPanel = new JPanel(new FlowLayout(FlowLayout.LEFT,6,6));
        removeStudentPanel.setBorder(BorderFactory.createTitledBorder("Remove Student"));
        JComboBox<String> studentCombo = new JComboBox<>();
        ArrayList<String> allStudents = StudentCourseSystem.getAllStudents();
        for (String s : allStudents) studentCombo.addItem(s);
        JButton removeStudent = new JButton("Remove Student");
        
        removeStudentPanel.add(new JLabel("Select Student:"));
        removeStudentPanel.add(studentCombo);
        removeStudentPanel.add(removeStudent);

        // ===== FACULTY PANEL =====
        JPanel facultyPanel = new JPanel(new FlowLayout(FlowLayout.LEFT,6,6));
        facultyPanel.setBorder(BorderFactory.createTitledBorder("Add Faculty & Assign Course"));
        JTextField facultyUserField = new JTextField(12);
        facultyUserField.setToolTipText("Faculty Username");
        JPasswordField facultyPassField = new JPasswordField(12);
        facultyPassField.setToolTipText("Faculty Password");
        JComboBox<String> courseCombo = new JComboBox<>();
        for (String c : StudentCourseSystem.getAllCourses()) courseCombo.addItem(c);
        JButton addFaculty = new JButton("Add Faculty");
        
        facultyPanel.add(new JLabel("Faculty:"));
        facultyPanel.add(facultyUserField);
        facultyPanel.add(new JLabel("Pass:"));
        facultyPanel.add(facultyPassField);
        facultyPanel.add(new JLabel("Course:"));
        facultyPanel.add(courseCombo);
        facultyPanel.add(addFaculty);

        // ===== REMOVE FACULTY PANEL =====
        JPanel removeFacultyPanel = new JPanel(new FlowLayout(FlowLayout.LEFT,6,6));
        removeFacultyPanel.setBorder(BorderFactory.createTitledBorder("Remove Faculty"));
        JComboBox<String> facultyCombo = new JComboBox<>();
        ArrayList<String> allFaculty = StudentCourseSystem.getAllFaculty();
        for (String f : allFaculty) facultyCombo.addItem(f);
        JButton removeFaculty = new JButton("Remove Faculty");
        
        removeFacultyPanel.add(new JLabel("Select Faculty:"));
        removeFacultyPanel.add(facultyCombo);
        removeFacultyPanel.add(removeFaculty);

        // Combine controls
        JPanel topPanel = new JPanel(new BorderLayout(6,6));
        topPanel.add(courseControls, BorderLayout.NORTH);
        JPanel middlePanel = new JPanel(new BorderLayout(6,6));
        middlePanel.add(studentPanel, BorderLayout.NORTH);
        JPanel studentOpsPanel = new JPanel(new BorderLayout(6,6));
        studentOpsPanel.add(removeStudentPanel, BorderLayout.NORTH);
        JPanel facultyOpsPanel = new JPanel(new BorderLayout(6,6));
        facultyOpsPanel.add(facultyPanel, BorderLayout.NORTH);
        facultyOpsPanel.add(removeFacultyPanel, BorderLayout.SOUTH);
        studentOpsPanel.add(facultyOpsPanel, BorderLayout.SOUTH);
        middlePanel.add(studentOpsPanel, BorderLayout.SOUTH);
        topPanel.add(middlePanel, BorderLayout.SOUTH);

        add(listScroll, BorderLayout.WEST);
        add(right, BorderLayout.CENTER);
        add(topPanel, BorderLayout.NORTH);

        addCourse.addActionListener(e -> {
            String course = courseField.getText().trim();
            if(!course.isEmpty()) {
                if (StudentCourseSystem.addCourse(course)) {
                    JOptionPane.showMessageDialog(this, "Added: " + course);
                    courseModel.addElement(course);
                    courseCombo.addItem(course);
                    courseField.setText("");
                } else {
                    JOptionPane.showMessageDialog(this, "Failed to add (may exist)");
                }
            }
        });

        deleteCourse.addActionListener(e -> {
            String sel = courseList.getSelectedValue();
            if (sel != null) {
                if (StudentCourseSystem.deleteCourse(sel)) {
                    JOptionPane.showMessageDialog(this, "Removed: " + sel);
                    courseModel.removeElement(sel);
                    courseCombo.removeItem(sel);
                } else {
                    JOptionPane.showMessageDialog(this, "Failed to delete");
                }
            }
        });

        viewStudents.addActionListener(e -> displayStudents());

        refresh.addActionListener(e -> {
            courseModel.clear();
            for (String c : StudentCourseSystem.getAllCourses()) courseModel.addElement(c);
            // Refresh student combo
            studentCombo.removeAllItems();
            for (String s : StudentCourseSystem.getAllStudents()) {
                studentCombo.addItem(s);
            }
            // Refresh faculty combo
            facultyCombo.removeAllItems();
            for (String f : StudentCourseSystem.getAllFaculty()) {
                facultyCombo.addItem(f);
            }
        });

        addStudent.addActionListener(e -> {
            String username = studentUserField.getText().trim();
            String password = new String(studentPassField.getPassword());

            if (username.isEmpty() || password.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Username and password cannot be empty");
                return;
            }

            if (StudentCourseSystem.registerStudent(username, password)) {
                JOptionPane.showMessageDialog(this, "Student added successfully: " + username);
                studentUserField.setText("");
                studentPassField.setText("");
                // Refresh student combo
                studentCombo.removeAllItems();
                for (String s : StudentCourseSystem.getAllStudents()) {
                    studentCombo.addItem(s);
                }
            } else {
                JOptionPane.showMessageDialog(this, "Failed to add student (may already exist)");
            }
        });

        removeStudent.addActionListener(e -> {
            String selectedStudent = (String) studentCombo.getSelectedItem();

            if (selectedStudent == null || selectedStudent.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please select a student to remove");
                return;
            }

            int confirm = JOptionPane.showConfirmDialog(this, 
                "Are you sure you want to remove student: " + selectedStudent + "?", 
                "Confirm Removal", 
                JOptionPane.YES_NO_OPTION);

            if (confirm == JOptionPane.YES_OPTION) {
                if (StudentCourseSystem.deleteStudent(selectedStudent)) {
                    JOptionPane.showMessageDialog(this, "Student removed successfully: " + selectedStudent);
                    studentCombo.removeItem(selectedStudent);
                } else {
                    JOptionPane.showMessageDialog(this, "Failed to remove student");
                }
            }
        });

        addFaculty.addActionListener(e -> {
            String username = facultyUserField.getText().trim();
            String password = new String(facultyPassField.getPassword());
            String course = (String) courseCombo.getSelectedItem();

            if (username.isEmpty() || password.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Username and password cannot be empty");
                return;
            }

            if (course == null || course.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please select a course");
                return;
            }

            // Register faculty
            if (!StudentCourseSystem.authenticateFaculty(username, password)) {
                if (!StudentCourseSystem.registerFaculty(username, password)) {
                    JOptionPane.showMessageDialog(this, "Failed to register faculty");
                    return;
                }
            }

            // Assign course to faculty
            if (StudentCourseSystem.assignCourseToFaculty(username, course)) {
                JOptionPane.showMessageDialog(this, "Faculty added and assigned to course: " + course);
                facultyUserField.setText("");
                facultyPassField.setText("");
                // Refresh faculty combo
                facultyCombo.removeAllItems();
                for (String f : StudentCourseSystem.getAllFaculty()) {
                    facultyCombo.addItem(f);
                }
            } else {
                JOptionPane.showMessageDialog(this, "Course already assigned to this faculty or error occurred");
            }
        });

        removeFaculty.addActionListener(e -> {
            String selectedFaculty = (String) facultyCombo.getSelectedItem();

            if (selectedFaculty == null || selectedFaculty.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please select a faculty to remove");
                return;
            }

            int confirm = JOptionPane.showConfirmDialog(this, 
                "Are you sure you want to remove faculty: " + selectedFaculty + "?", 
                "Confirm Removal", 
                JOptionPane.YES_NO_OPTION);

            if (confirm == JOptionPane.YES_OPTION) {
                if (StudentCourseSystem.deleteFaculty(selectedFaculty)) {
                    JOptionPane.showMessageDialog(this, "Faculty removed successfully: " + selectedFaculty);
                    facultyCombo.removeItem(selectedFaculty);
                } else {
                    JOptionPane.showMessageDialog(this, "Failed to remove faculty");
                }
            }
        });

        StudentCourseSystem.addHomeMenu(this);
        setVisible(true);
    }

    void displayStudents() {
        area.setText("Student Details:\n\n");
        Map<String, ArrayList<String>> allStudents = StudentCourseSystem.getAllStudentsWithCourses();
        for(String student : allStudents.keySet()) {
            area.append("Username: " + student + "\n");
            area.append("Courses: " + allStudents.get(student) + "\n\n");
        }
    }
}