import java.io.*;
import java.util.*;


class StudentNotFoundException extends Exception {
    public StudentNotFoundException(String message) {
        super(message);
    }
}

class DuplicateStudentException extends Exception {
    public DuplicateStudentException(String message) {
        super(message);
    }
}


abstract class Person {
    protected String name;
    protected String email;

    public Person() {}

    public Person(String name, String email) {
        this.name = name;
        this.email = email;
    }

    public abstract void displayInfo();
}


class Student extends Person {
    private int rollNo;
    private String course;
    private double marks;

    public Student(int rollNo, String name, String email, String course, double marks) {
        super(name, email);
        this.rollNo = rollNo;
        this.course = course;
        this.marks = marks;
    }

    public int getRollNo() { return rollNo; }
    public double getMarks() { return marks; }
    public void setMarks(double marks) { this.marks = marks; }

    public String toFileRecord() {
        return rollNo + "," + name + "," + email + "," + course + "," + marks;
    }

    @Override
    public void displayInfo() {
        System.out.println("Roll No: " + rollNo);
        System.out.println("Name   : " + name);
        System.out.println("Email  : " + email);
        System.out.println("Course : " + course);
        System.out.println("Marks  : " + marks);
        System.out.println("---------------------------");
    }

    // Method overloading example (polymorphism – compile time)
    public void displayInfo(String prefix) {
        System.out.println(prefix);
        displayInfo();
    }
}


interface StudentOperations {
    void addStudent(Student student) throws DuplicateStudentException;
    void updateStudent(int rollNo, double newMarks) throws StudentNotFoundException;
    void deleteStudent(int rollNo) throws StudentNotFoundException;
    Student searchStudent(int rollNo) throws StudentNotFoundException;
    List<Student> getAllStudents();
    List<Student> getStudentsSortedByMarks();
    void loadFromFile(String fileName);
    void saveToFile(String fileName);
}

class StudentManager implements StudentOperations {
    // Use HashMap for fast search/delete by rollNo
    private Map<Integer, Student> studentMap = new HashMap<>();

    @Override
    public synchronized void addStudent(Student student) throws DuplicateStudentException {
        if (studentMap.containsKey(student.getRollNo())) {
            throw new DuplicateStudentException("Student with roll no " + student.getRollNo() + " already exists.");
        }
        studentMap.put(student.getRollNo(), student);
    }

    @Override
    public synchronized void updateStudent(int rollNo, double newMarks) throws StudentNotFoundException {
        Student s = studentMap.get(rollNo);
        if (s == null) {
            throw new StudentNotFoundException("Student with roll no " + rollNo + " not found.");
        }
        s.setMarks(newMarks);
    }

    @Override
    public synchronized void deleteStudent(int rollNo) throws StudentNotFoundException {
        if (studentMap.remove(rollNo) == null) {
            throw new StudentNotFoundException("Student with roll no " + rollNo + " not found.");
        }
    }

    @Override
    public synchronized Student searchStudent(int rollNo) throws StudentNotFoundException {
        Student s = studentMap.get(rollNo);
        if (s == null) {
            throw new StudentNotFoundException("Student with roll no " + rollNo + " not found.");
        }
        return s;
    }

    @Override
    public synchronized List<Student> getAllStudents() {
        return new ArrayList<>(studentMap.values());
    }

    @Override
    public synchronized List<Student> getStudentsSortedByMarks() {
        List<Student> list = new ArrayList<>(studentMap.values());
        // Sort by marks descending
        list.sort(Comparator.comparingDouble(Student::getMarks).reversed());
        return list;
    }

    @Override
    public void loadFromFile(String fileName) {
        File file = new File(fileName);
        if (!file.exists()) {
            System.out.println("No existing file found. Starting with an empty record set.");
            return;
        }

        // Simulate loading using a thread
        Thread loader = new Thread(() -> {
            System.out.print("Loading records");
            try (BufferedReader br = new BufferedReader(new FileReader(file))) {
                String line;
                int count = 0;
                while ((line = br.readLine()) != null) {
                    System.out.print(".");
                    String[] parts = line.split(",");
                    if (parts.length != 5) continue;
                    try {
                        int roll = Integer.parseInt(parts[0].trim());
                        String name = parts[1].trim();
                        String email = parts[2].trim();
                        String course = parts[3].trim();
                        double marks = Double.parseDouble(parts[4].trim());
                        Student s = new Student(roll, name, email, course, marks);
                        studentMap.put(roll, s);
                        count++;
                    } catch (NumberFormatException e) {
                        // skip invalid line
                    }
                }
                System.out.println("\nLoaded " + count + " records from file.");
            } catch (IOException e) {
                System.out.println("\nError loading from file: " + e.getMessage());
            }
        });

        loader.start();
        try {
            loader.join();
        } catch (InterruptedException ignored) {}
    }

    @Override
    public void saveToFile(String fileName) {
        // Simulate saving with a loader thread
        Thread saver = new Thread(() -> {
            System.out.print("Saving records");
            try (BufferedWriter bw = new BufferedWriter(new FileWriter(fileName))) {
                for (Student s : studentMap.values()) {
                    System.out.print(".");
                    bw.write(s.toFileRecord());
                    bw.newLine();
                    try {
                        Thread.sleep(100); // small pause to show "loading"
                    } catch (InterruptedException ignored) {}
                }
                System.out.println("\nAll records saved successfully.");
            } catch (IOException e) {
                System.out.println("\nError saving to file: " + e.getMessage());
            }
        });

        saver.start();
        try {
            saver.join();
        } catch (InterruptedException ignored) {}
    }
}


public class StudentManagementSystem {

    private static final String FILE_NAME = "students.txt";

    public static void main(String[] args) {
        StudentManager manager = new StudentManager();
        manager.loadFromFile(FILE_NAME);

        Scanner sc = new Scanner(System.in);

        while (true) {
            System.out.println("\n===== Student Record Management System =====");
            System.out.println("1. Add Student");
            System.out.println("2. Update Student Marks");
            System.out.println("3. Delete Student");
            System.out.println("4. Search Student");
            System.out.println("5. View All Students");
            System.out.println("6. View Students Sorted by Marks");
            System.out.println("7. Exit (Save & Quit)");
            System.out.print("Enter your choice: ");

            int choice = -1;
            try {
                choice = Integer.parseInt(sc.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid numeric choice.");
                continue;
            }

            try {
                switch (choice) {
                    case 1 -> addStudentFlow(sc, manager);
                    case 2 -> updateStudentFlow(sc, manager);
                    case 3 -> deleteStudentFlow(sc, manager);
                    case 4 -> searchStudentFlow(sc, manager);
                    case 5 -> viewAllStudentsFlow(manager);
                    case 6 -> viewSortedStudentsFlow(manager);
                    case 7 -> {
                        // Save and exit
                        manager.saveToFile(FILE_NAME);
                        System.out.println("Exiting application. Goodbye!");
                        sc.close();
                        return;
                    }
                    default -> System.out.println("Invalid choice. Please try again.");
                }
            } catch (Exception e) {
                // Top-level catch to avoid crash
                System.out.println("Error: " + e.getMessage());
            } finally {
                // finally to show control returning to menu
                System.out.println("Returning to main menu...");
            }
        }
    }



    private static void addStudentFlow(Scanner sc, StudentManager manager) {
        try {
            System.out.print("Enter Roll No: ");
            int roll = Integer.parseInt(sc.nextLine().trim());

            System.out.print("Enter Name: ");
            String name = sc.nextLine().trim();

            System.out.print("Enter Email: ");
            String email = sc.nextLine().trim();

            System.out.print("Enter Course: ");
            String course = sc.nextLine().trim();

            System.out.print("Enter Marks: ");
            double marks = Double.parseDouble(sc.nextLine().trim());

            if (name.isEmpty() || email.isEmpty() || course.isEmpty()) {
                throw new IllegalArgumentException("Name, Email, and Course cannot be empty.");
            }
            if (marks < 0 || marks > 100) {
                throw new IllegalArgumentException("Marks must be between 0 and 100.");
            }

            // Wrapper + autoboxing example (not required but shows concept)
            Integer rollWrapper = roll;
            Double marksWrapper = marks;
            Student s = new Student(rollWrapper, name, email, course, marksWrapper);
            manager.addStudent(s);
            System.out.println("Student added successfully.");

        } catch (NumberFormatException e) {
            System.out.println("Invalid number format. Please try again.");
        } catch (DuplicateStudentException | IllegalArgumentException e) {
            System.out.println("Could not add student: " + e.getMessage());
        }
    }

    private static void updateStudentFlow(Scanner sc, StudentManager manager) {
        try {
            System.out.print("Enter Roll No to update: ");
            int roll = Integer.parseInt(sc.nextLine().trim());

            System.out.print("Enter new marks: ");
            double marks = Double.parseDouble(sc.nextLine().trim());

            if (marks < 0 || marks > 100) {
                throw new IllegalArgumentException("Marks must be between 0 and 100.");
            }

            manager.updateStudent(roll, marks);
            System.out.println("Student marks updated successfully.");
        } catch (NumberFormatException e) {
            System.out.println("Invalid number format.");
        } catch (StudentNotFoundException | IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
    }

    private static void deleteStudentFlow(Scanner sc, StudentManager manager) {
        try {
            System.out.print("Enter Roll No to delete: ");
            int roll = Integer.parseInt(sc.nextLine().trim());
            manager.deleteStudent(roll);
            System.out.println("Student deleted successfully.");
        } catch (NumberFormatException e) {
            System.out.println("Invalid number format.");
        } catch (StudentNotFoundException e) {
            System.out.println(e.getMessage());
        }
    }

    private static void searchStudentFlow(Scanner sc, StudentManager manager) {
        try {
            System.out.print("Enter Roll No to search: ");
            int roll = Integer.parseInt(sc.nextLine().trim());
            Student s = manager.searchStudent(roll);
            System.out.println("Student found:");
            s.displayInfo();
        } catch (NumberFormatException e) {
            System.out.println("Invalid number format.");
        } catch (StudentNotFoundException e) {
            System.out.println(e.getMessage());
        }
    }

    private static void viewAllStudentsFlow(StudentManager manager) {
        List<Student> students = manager.getAllStudents();
        if (students.isEmpty()) {
            System.out.println("No student records to display.");
            return;
        }

        System.out.println("\n--- All Students ---");
        // Using Iterator to display
        Iterator<Student> it = students.iterator();
        while (it.hasNext()) {
            it.next().displayInfo();
        }
    }

    private static void viewSortedStudentsFlow(StudentManager manager) {
        List<Student> students = manager.getStudentsSortedByMarks();
        if (students.isEmpty()) {
            System.out.println("No student records to display.");
            return;
        }

        System.out.println("\n--- Students Sorted by Marks (High to Low) ---");
        for (Student s : students) {
            s.displayInfo();
        }
    }
}
