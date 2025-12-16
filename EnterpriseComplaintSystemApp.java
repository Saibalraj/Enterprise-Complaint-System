/*
| Role  | Username | Password |
| ----- | -------- | -------- |
| Admin | admin    | admin123 |
| Staff | staff    | staff123 |
*/



import java.awt.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.*;

public class EnterpriseComplaintSystemApp {

    // ================= DATA =================
    static class Complaint {
        String id, customer, description, status, createdBy, date;
        Complaint(String id, String customer, String desc, String status, String user, String date) {
            this.id = id;
            this.customer = customer;
            this.description = desc;
            this.status = status;
            this.createdBy = user;
            this.date = date;
        }
    }

    static List<Complaint> complaints = new ArrayList<>();
    static final Path FILE = Paths.get("complaints.csv");
    static int idCounter = 1;
    static String loggedUser, role;

    // ================= LOGIN =================
    public static void main(String[] args) {
        SwingUtilities.invokeLater(EnterpriseComplaintSystemApp::loginUI);
    }

    static void loginUI() {
        JFrame f = new JFrame("Complaint System - Login");
        f.setSize(350, 220);
        f.setLocationRelativeTo(null);
        f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JPanel p = new JPanel(new GridLayout(4,2,10,10));
        p.setBorder(new EmptyBorder(20,20,20,20));

        JTextField user = new JTextField();
        JPasswordField pass = new JPasswordField();

        p.add(new JLabel("Username"));
        p.add(user);
        p.add(new JLabel("Password"));
        p.add(pass);

        JButton login = new JButton("Login");
        JLabel msg = new JLabel("", SwingConstants.CENTER);
        msg.setForeground(Color.RED);

        p.add(login);
        p.add(msg);

        f.add(p);
        f.setVisible(true);

        login.addActionListener(e -> {
            String u = user.getText();
            String pw = new String(pass.getPassword());

            if (u.equals("admin") && pw.equals("admin123")) {
                loggedUser = "Admin"; role = "ADMIN";
            } else if (u.equals("staff") && pw.equals("staff123")) {
                loggedUser = "Staff"; role = "STAFF";
            } else {
                msg.setText("Invalid Login");
                return;
            }
            f.dispose();
            loadData();
            dashboard();
        });
    }

    // ================= DASHBOARD =================
    static void dashboard() {
        JFrame f = new JFrame("Enterprise Complaint Management System");
        f.setSize(1000, 600);
        f.setLocationRelativeTo(null);
        f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        DefaultTableModel model = new DefaultTableModel(
                new String[]{"ID","Customer","Description","Status","Created By","Date"},0) {
            public boolean isCellEditable(int r,int c){ return false; }
        };

        JTable table = new JTable(model);
        table.setRowHeight(24);
        JScrollPane sp = new JScrollPane(table);

        JTextField search = new JTextField(20);

        JComboBox<String> filter = new JComboBox<>(new String[]{
                "All","Open","In Progress","Resolved","Closed"
        });

        JButton add = new JButton("Add");
        JButton edit = new JButton("Edit");
        JButton del = new JButton("Delete");
        JButton export = new JButton("Export CSV");

        if (!role.equals("ADMIN")) del.setEnabled(false);

        JPanel top = new JPanel(new BorderLayout());
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT));

        left.add(new JLabel("Search:"));
        left.add(search);
        left.add(new JLabel("Status:"));
        left.add(filter);

        right.add(add);
        right.add(edit);
        right.add(del);
        right.add(export);

        top.add(left,BorderLayout.WEST);
        top.add(right,BorderLayout.EAST);

        f.add(top,BorderLayout.NORTH);
        f.add(sp,BorderLayout.CENTER);

        reload(model);

        TableRowSorter<TableModel> sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);

        search.getDocument().addDocumentListener(new DocumentListener(){
            public void insertUpdate(DocumentEvent e){apply();}
            public void removeUpdate(DocumentEvent e){apply();}
            public void changedUpdate(DocumentEvent e){apply();}
            void apply(){
                sorter.setRowFilter(RowFilter.regexFilter("(?i)"+search.getText()));
            }
        });

        filter.addActionListener(e -> {
            String s = filter.getSelectedItem().toString();
            if (s.equals("All")) sorter.setRowFilter(null);
            else sorter.setRowFilter(RowFilter.regexFilter(s,3));
        });

        add.addActionListener(e -> addComplaint(model));
        edit.addActionListener(e -> editComplaint(table,model));
        del.addActionListener(e -> deleteComplaint(table,model));
        export.addActionListener(e -> exportCSV());

        f.setVisible(true);
    }

    // ================= CRUD =================
    static void addComplaint(DefaultTableModel model) {
        JTextField cust = new JTextField();
        JTextArea desc = new JTextArea(3,20);
        JComboBox<String> status = new JComboBox<>(new String[]{
                "Open","In Progress","Resolved","Closed"
        });

        int r = JOptionPane.showConfirmDialog(null,new Object[]{
                "Customer:",cust,
                "Description:",new JScrollPane(desc),
                "Status:",status
        },"Add Complaint",JOptionPane.OK_CANCEL_OPTION);

        if (r==JOptionPane.OK_OPTION) {
            Complaint c = new Complaint(
                    "CMP"+(idCounter++),
                    cust.getText(),
                    desc.getText(),
                    status.getSelectedItem().toString(),
                    loggedUser,
                    LocalDate.now().toString()
            );
            complaints.add(c);
            reload(model);
            saveData();
        }
    }

    static void editComplaint(JTable t, DefaultTableModel m) {
        int r = t.getSelectedRow();
        if (r==-1) return;
        r = t.convertRowIndexToModel(r);
        Complaint c = complaints.get(r);

        JTextField cust = new JTextField(c.customer);
        JTextArea desc = new JTextArea(c.description);
        JComboBox<String> status = new JComboBox<>(new String[]{
                "Open","In Progress","Resolved","Closed"
        });
        status.setSelectedItem(c.status);

        int x = JOptionPane.showConfirmDialog(null,new Object[]{
                "Customer:",cust,
                "Description:",new JScrollPane(desc),
                "Status:",status
        },"Edit Complaint",JOptionPane.OK_CANCEL_OPTION);

        if (x==JOptionPane.OK_OPTION) {
            c.customer=cust.getText();
            c.description=desc.getText();
            c.status=status.getSelectedItem().toString();
            reload(m);
            saveData();
        }
    }

    static void deleteComplaint(JTable t, DefaultTableModel m) {
        int r = t.getSelectedRow();
        if (r==-1) return;
        r = t.convertRowIndexToModel(r);
        if (JOptionPane.showConfirmDialog(null,"Delete complaint?",
                "Confirm",JOptionPane.YES_NO_OPTION)==0){
            complaints.remove(r);
            reload(m);
            saveData();
        }
    }

    // ================= STORAGE =================
    static void saveData() {
        try {
            List<String> lines = new ArrayList<>();
            for (Complaint c:complaints)
                lines.add(String.join(",",
                        c.id,c.customer,c.description.replace(","," "),
                        c.status,c.createdBy,c.date));
            Files.write(FILE,lines,StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,StandardOpenOption.TRUNCATE_EXISTING);
        } catch(Exception e){e.printStackTrace();}
    }

    static void loadData() {
        complaints.clear();
        if (!Files.exists(FILE)) return;
        try {
            for (String l:Files.readAllLines(FILE)) {
                String[] p=l.split(",",-1);
                complaints.add(new Complaint(p[0],p[1],p[2],p[3],p[4],p[5]));
                idCounter++;
            }
        } catch(Exception e){e.printStackTrace();}
    }

    static void reload(DefaultTableModel m) {
        m.setRowCount(0);
        for (Complaint c:complaints)
            m.addRow(new Object[]{
                    c.id,c.customer,c.description,c.status,c.createdBy,c.date
            });
    }

    static void exportCSV() {
        try {
            Files.copy(FILE, Paths.get("complaints_export.csv"),
                    StandardCopyOption.REPLACE_EXISTING);
            JOptionPane.showMessageDialog(null,"Exported to complaints_export.csv");
        } catch(Exception e){e.printStackTrace();}
    }
}
