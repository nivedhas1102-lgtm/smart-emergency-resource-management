package com.smartemergency;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.*;
import java.util.Base64;

public class Main {
    static final Color NAVY = new Color(20, 32, 55), BG = new Color(242, 245, 250),
            BLUE = new Color(48, 105, 220), TEXT = new Color(35, 47, 66);
    static User currentUser;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignored) {}
            if (!Database.testConnection()) {
                JOptionPane.showMessageDialog(null,
                    "Cannot connect to MySQL. Check database/schema.sql and src/main/resources/db.properties.",
                    "Database connection", JOptionPane.ERROR_MESSAGE);
            }
            new LoginFrame().setVisible(true);
        });
    }

    record User(int id, String name, String email, String role) {}

    static class Database {
        static PropertiesConfig config = PropertiesConfig.load();
        static Connection get() throws SQLException {
            return DriverManager.getConnection(config.url, config.user, config.password);
        }
        static boolean testConnection() {
            try (Connection c = get()) { return true; } catch (SQLException e) { return false; }
        }
    }
    static class PropertiesConfig {
        String url="jdbc:mysql://localhost:3306/smart_emergency?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
        String user="root", password="";
        static PropertiesConfig load() {
            PropertiesConfig c = new PropertiesConfig();
            try (var in = Main.class.getResourceAsStream("/db.properties")) {
                if (in != null) { java.util.Properties p = new java.util.Properties(); p.load(in);
                    c.url=p.getProperty("db.url",c.url); c.user=p.getProperty("db.user",c.user);
                    c.password=p.getProperty("db.password",c.password); }
            } catch (Exception e) { e.printStackTrace(); }
            return c;
        }
    }
    static String hash(String password, String saltText) throws Exception {
        byte[] salt = Base64.getDecoder().decode(saltText);
        var spec = new javax.crypto.spec.PBEKeySpec(password.toCharArray(), salt, 120000, 256);
        byte[] key = javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        return Base64.getEncoder().encodeToString(key);
    }
    static String newSalt() {
        byte[] b=new byte[16]; new SecureRandom().nextBytes(b); return Base64.getEncoder().encodeToString(b);
    }
    static String makePasswordHash(String password) throws Exception {
        String salt=newSalt(); return salt+":"+hash(password,salt);
    }
    static boolean verify(String password,String stored) throws Exception {
        String[] p=stored.split(":"); return p.length==2 && MessageDigest.isEqual(hash(password,p[0]).getBytes(),p[1].getBytes());
    }

    static class LoginFrame extends JFrame {
        JTextField email = new JTextField(); JPasswordField pass = new JPasswordField();
        LoginFrame() {
            setTitle("Smart Emergency | Sign in"); setSize(850,520); setLocationRelativeTo(null); setDefaultCloseOperation(EXIT_ON_CLOSE);
            JPanel root=new JPanel(new GridLayout(1,2)); root.add(heroPanel());
            JPanel form=new JPanel(); form.setBackground(Color.WHITE); form.setBorder(new EmptyBorder(55,45,45,45));
            form.setLayout(new BoxLayout(form,BoxLayout.Y_AXIS));
            JLabel title=new JLabel("Welcome back"); title.setFont(new Font("Segoe UI",Font.BOLD,28)); title.setForeground(TEXT);
            JLabel sub=new JLabel("Sign in to manage emergency resources"); sub.setForeground(Color.GRAY);
            form.add(title); form.add(Box.createVerticalStrut(8)); form.add(sub); form.add(Box.createVerticalStrut(30));
            field(form,"Email address",email); field(form,"Password",pass);
            JButton login=button("Sign in",BLUE); login.addActionListener(e->login());
            JButton register=button("Create an account",new Color(230,237,250)); register.setForeground(BLUE);
            register.addActionListener(e->{new RegisterFrame().setVisible(true);});
            form.add(Box.createVerticalStrut(15)); form.add(login); form.add(Box.createVerticalStrut(10)); form.add(register);
            JLabel note=new JLabel("Demo: register a new account to get started."); note.setFont(new Font("Segoe UI",Font.PLAIN,11)); note.setForeground(Color.GRAY);
            form.add(Box.createVerticalStrut(22)); form.add(note); root.add(form); setContentPane(root);
        }
        void login() {
            try(Connection c=Database.get(); PreparedStatement ps=c.prepareStatement("SELECT * FROM users WHERE email=?")) {
                ps.setString(1,email.getText().trim());
                try(ResultSet rs=ps.executeQuery()) {
                    if(rs.next() && verify(new String(pass.getPassword()),rs.getString("password_hash"))) {
                        currentUser=new User(rs.getInt("id"),rs.getString("full_name"),rs.getString("email"),rs.getString("role"));
                        dispose(); new Dashboard().setVisible(true);
                    } else JOptionPane.showMessageDialog(this,"Invalid email or password.");
                }
            } catch(Exception ex) { error(this,ex); }
        }
    }
    static class RegisterFrame extends JFrame {
        JTextField name=new JTextField(), email=new JTextField(); JPasswordField password=new JPasswordField();
        RegisterFrame() {
            setTitle("Create account"); setSize(420,430); setLocationRelativeTo(null);
            JPanel p=new JPanel(); p.setBackground(Color.WHITE); p.setBorder(new EmptyBorder(28,35,28,35)); p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS));
            JLabel t=new JLabel("Create your account"); t.setFont(new Font("Segoe UI",Font.BOLD,24)); p.add(t);
            field(p,"Full name",name); field(p,"Email",email); field(p,"Password (8+ characters)",password);
            JButton b=button("Register",BLUE); b.addActionListener(e->register()); p.add(Box.createVerticalStrut(15)); p.add(b); setContentPane(p);
        }
        void register() {
            String n=name.getText().trim(), em=email.getText().trim(), pw=new String(password.getPassword());
            if(n.isEmpty()||em.isEmpty()||pw.length()<8){JOptionPane.showMessageDialog(this,"Enter name, valid email and password with at least 8 characters.");return;}
            try(Connection c=Database.get();PreparedStatement ps=c.prepareStatement("INSERT INTO users(full_name,email,password_hash) VALUES(?,?,?)")) {
                ps.setString(1,n);ps.setString(2,em);ps.setString(3,makePasswordHash(pw));ps.executeUpdate();
                JOptionPane.showMessageDialog(this,"Account created. You can now sign in.");dispose();
            } catch(Exception ex){error(this,ex);}
        }
    }

    static class Dashboard extends JFrame {
        JPanel content=new JPanel(new BorderLayout()); JLabel heading=new JLabel("Overview");
        Dashboard() {
            setTitle("Smart Emergency Resource Management"); setSize(1180,760); setMinimumSize(new Dimension(980,650));
            setLocationRelativeTo(null); setDefaultCloseOperation(EXIT_ON_CLOSE);
            JPanel shell=new JPanel(new BorderLayout()); shell.add(sidebar(),BorderLayout.WEST);
            JPanel main=new JPanel(new BorderLayout(0,18)); main.setBackground(BG); main.setBorder(new EmptyBorder(25,28,25,28));
            JPanel top=new JPanel(new BorderLayout()); top.setOpaque(false);
            heading.setFont(new Font("Segoe UI",Font.BOLD,27)); heading.setForeground(TEXT);
            JLabel who=new JLabel("Signed in: "+currentUser.name()+"  •  "+currentUser.role()); who.setForeground(Color.GRAY);
            top.add(heading,BorderLayout.WEST); top.add(who,BorderLayout.EAST); main.add(top,BorderLayout.NORTH);
            content.setOpaque(false); main.add(content,BorderLayout.CENTER); shell.add(main,BorderLayout.CENTER); setContentPane(shell);
            showOverview();
        }
        JPanel sidebar() {
            JPanel p=new JPanel();p.setBackground(NAVY);p.setPreferredSize(new Dimension(225,1));p.setBorder(new EmptyBorder(25,16,20,16));p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS));
            JLabel brand=new JLabel("<html><font color='#ffffff'>✚  SMART</font><br><font color='#8fb3ff'>   EMERGENCY</font></html>");
            brand.setFont(new Font("Segoe UI",Font.BOLD,20));p.add(brand);p.add(Box.createVerticalStrut(35));
            nav(p,"Overview",this::showOverview); nav(p,"Emergency Requests",this::showRequests);
            nav(p,"Hospitals",this::showHospitals); nav(p,"Ambulances",this::showAmbulances); nav(p,"Blood Donors",this::showDonors);
            p.add(Box.createVerticalGlue()); nav(p,"Sign out",()->{dispose();new LoginFrame().setVisible(true);}); return p;
        }
        void nav(JPanel p,String label,Runnable action) {
            JButton b=new JButton(label);b.setAlignmentX(Component.LEFT_ALIGNMENT);b.setMaximumSize(new Dimension(190,42));
            b.setForeground(Color.WHITE);b.setBackground(new Color(31,47,76));b.setFocusPainted(false);b.setBorder(new EmptyBorder(10,14,10,10));
            b.addActionListener(e->action.run());p.add(b);p.add(Box.createVerticalStrut(8));
        }
        void render(String title, JComponent component) { heading.setText(title); content.removeAll(); content.add(component,BorderLayout.CENTER);content.revalidate();content.repaint(); }
        void showOverview() {
            JPanel p=new JPanel(new BorderLayout(0,18));p.setOpaque(false);
            JPanel cards=new JPanel(new GridLayout(1,4,14,0));cards.setOpaque(false);
            cards.add(stat("Open requests",count("SELECT COUNT(*) FROM emergency_requests WHERE status IN ('PENDING','ACCEPTED','IN_PROGRESS')"),"Needs attention"));
            cards.add(stat("Hospitals",count("SELECT COUNT(*) FROM hospitals"),"Registered resources"));
            cards.add(stat("Available ambulances",count("SELECT COUNT(*) FROM ambulances WHERE status='AVAILABLE'"),"Ready in database"));
            cards.add(stat("Available donors",count("SELECT COUNT(*) FROM blood_donors WHERE available=TRUE"),"Opt-in demo records"));
            p.add(cards,BorderLayout.NORTH);
            JPanel lower=new JPanel(new BorderLayout(0,10));lower.setBackground(Color.WHITE);lower.setBorder(new EmptyBorder(20,20,20,20));
            JLabel h=new JLabel("Recent emergency requests");h.setFont(new Font("Segoe UI",Font.BOLD,18));lower.add(h,BorderLayout.NORTH);
            lower.add(tablePanel("SELECT id,patient_name,emergency_type,priority,status,location,created_at FROM emergency_requests ORDER BY created_at DESC LIMIT 8"),BorderLayout.CENTER);
            p.add(lower,BorderLayout.CENTER);render("Overview",p);
        }
        JPanel stat(String title,String value,String caption) {
            JPanel p=new JPanel();p.setBackground(Color.WHITE);p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(230,234,241)),new EmptyBorder(16,16,16,16)));p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS));
            JLabel a=new JLabel(title);a.setForeground(Color.GRAY);a.setFont(new Font("Segoe UI",Font.PLAIN,13));
            JLabel b=new JLabel(value);b.setForeground(TEXT);b.setFont(new Font("Segoe UI",Font.BOLD,29));
            JLabel c=new JLabel(caption);c.setForeground(new Color(100,115,135));c.setFont(new Font("Segoe UI",Font.PLAIN,11));
            p.add(a);p.add(Box.createVerticalStrut(9));p.add(b);p.add(Box.createVerticalStrut(5));p.add(c);return p;
        }
        String count(String sql) { try(Connection c=Database.get();Statement s=c.createStatement();ResultSet r=s.executeQuery(sql)){return r.next()?r.getString(1):"0";}catch(Exception e){return "—";} }
        JPanel tablePanel(String sql) {
            JPanel p=new JPanel(new BorderLayout());p.setBackground(Color.WHITE);
            try(Connection c=Database.get();Statement s=c.createStatement();ResultSet rs=s.executeQuery(sql)) {
                ResultSetMetaData md=rs.getMetaData();int n=md.getColumnCount();String[] cols=new String[n];for(int i=0;i<n;i++)cols[i]=md.getColumnLabel(i+1);
                DefaultTableModel model=new DefaultTableModel(cols,0){public boolean isCellEditable(int r,int c){return false;}};
                while(rs.next()){Object[] row=new Object[n];for(int i=0;i<n;i++)row[i]=rs.getObject(i+1);model.addRow(row);}
                JTable t=new JTable(model);styleTable(t);p.add(new JScrollPane(t),BorderLayout.CENTER);
            } catch(Exception e){p.add(new JLabel("Could not load records: "+e.getMessage()));}return p;
        }
        void showRequests() {
            JPanel p=pageWithActions("Create request",()->createRequest());
            p.add(tablePanel("SELECT id,patient_name,emergency_type,blood_group,location,priority,status,created_at FROM emergency_requests ORDER BY created_at DESC"),BorderLayout.CENTER);
            JButton update=button("Update selected status",BLUE);update.addActionListener(e->updateRequestStatus());p.add(update,BorderLayout.SOUTH);render("Emergency Requests",p);
        }
        void createRequest() {
            JTextField patient=new JTextField(),type=new JTextField(),blood=new JTextField(),loc=new JTextField(),details=new JTextField();
            JComboBox<String> priority=new JComboBox<>(new String[]{"LOW","MEDIUM","HIGH","CRITICAL"});
            JPanel f=formPanel(new String[]{"Patient name","Emergency type","Blood group (optional)","Location","Details","Priority"},new JComponent[]{patient,type,blood,loc,details,priority});
            if(JOptionPane.showConfirmDialog(this,f,"New emergency request",JOptionPane.OK_CANCEL_OPTION)==JOptionPane.OK_OPTION) {
                if(patient.getText().isBlank()||type.getText().isBlank()||loc.getText().isBlank()){JOptionPane.showMessageDialog(this,"Patient, type and location are required.");return;}
                try(Connection c=Database.get();PreparedStatement s=c.prepareStatement("INSERT INTO emergency_requests(requester_id,patient_name,emergency_type,blood_group,location,details,priority) VALUES(?,?,?,?,?,?,?)")) {
                    s.setInt(1,currentUser.id());s.setString(2,patient.getText());s.setString(3,type.getText());s.setString(4,blood.getText().isBlank()?null:blood.getText().toUpperCase());s.setString(5,loc.getText());s.setString(6,details.getText());s.setString(7,(String)priority.getSelectedItem());s.executeUpdate();showRequests();
                }catch(Exception ex){error(this,ex);}
            }
        }
        void updateRequestStatus() {
            String id=JOptionPane.showInputDialog(this,"Enter request ID to update:");
            if(id==null)return;String status=(String)JOptionPane.showInputDialog(this,"Choose status","Update status",JOptionPane.PLAIN_MESSAGE,null,new String[]{"PENDING","ACCEPTED","IN_PROGRESS","COMPLETED","CANCELLED"},"ACCEPTED");
            if(status==null)return;
            try(Connection c=Database.get();PreparedStatement s=c.prepareStatement("UPDATE emergency_requests SET status=? WHERE id=?")){s.setString(1,status);s.setInt(2,Integer.parseInt(id));if(s.executeUpdate()==0)JOptionPane.showMessageDialog(this,"Request ID not found.");showRequests();}catch(Exception ex){error(this,ex);}
        }
        void showHospitals(){render("Hospitals",pageWithTable("Add hospital",()->addHospital(),"SELECT id,name,address,phone,emergency_beds,status FROM hospitals ORDER BY name"));}
        void addHospital(){JTextField n=new JTextField(),a=new JTextField(),ph=new JTextField(),beds=new JTextField("0");JComboBox<String> st=new JComboBox<>(new String[]{"AVAILABLE","BUSY","UNAVAILABLE"});JPanel f=formPanel(new String[]{"Hospital name","Address","Phone","Emergency beds","Status"},new JComponent[]{n,a,ph,beds,st});if(JOptionPane.showConfirmDialog(this,f,"Add hospital",0)==0)try(Connection c=Database.get();PreparedStatement s=c.prepareStatement("INSERT INTO hospitals(name,address,phone,emergency_beds,status) VALUES(?,?,?,?,?)")){s.setString(1,n.getText());s.setString(2,a.getText());s.setString(3,ph.getText());s.setInt(4,Integer.parseInt(beds.getText()));s.setString(5,(String)st.getSelectedItem());s.executeUpdate();showHospitals();}catch(Exception ex){error(this,ex);}}
        void showAmbulances(){render("Ambulances",pageWithTable("Add ambulance",()->addAmbulance(),"SELECT id,vehicle_number,driver_name,phone,location,status FROM ambulances ORDER BY vehicle_number"));}
        void addAmbulance(){JTextField v=new JTextField(),d=new JTextField(),ph=new JTextField(),l=new JTextField();JComboBox<String> st=new JComboBox<>(new String[]{"AVAILABLE","ON_CALL","MAINTENANCE"});JPanel f=formPanel(new String[]{"Vehicle number","Driver name","Phone","Location","Status"},new JComponent[]{v,d,ph,l,st});if(JOptionPane.showConfirmDialog(this,f,"Add ambulance",0)==0)try(Connection c=Database.get();PreparedStatement s=c.prepareStatement("INSERT INTO ambulances(vehicle_number,driver_name,phone,location,status) VALUES(?,?,?,?,?)")){s.setString(1,v.getText());s.setString(2,d.getText());s.setString(3,ph.getText());s.setString(4,l.getText());s.setString(5,(String)st.getSelectedItem());s.executeUpdate();showAmbulances();}catch(Exception ex){error(this,ex);}}
        void showDonors(){render("Blood Donors",pageWithTable("Add donor",()->addDonor(),"SELECT id,full_name,blood_group,phone,location,available FROM blood_donors ORDER BY blood_group"));}
        void addDonor(){JTextField n=new JTextField(),ph=new JTextField(),l=new JTextField();JComboBox<String> bg=new JComboBox<>(new String[]{"A+","A-","B+","B-","AB+","AB-","O+","O-"});JCheckBox av=new JCheckBox("Available",true);JPanel f=formPanel(new String[]{"Full name","Blood group","Phone","Location","Availability"},new JComponent[]{n,bg,ph,l,av});if(JOptionPane.showConfirmDialog(this,f,"Add donor",0)==0)try(Connection c=Database.get();PreparedStatement s=c.prepareStatement("INSERT INTO blood_donors(full_name,blood_group,phone,location,available) VALUES(?,?,?,?,?)")){s.setString(1,n.getText());s.setString(2,(String)bg.getSelectedItem());s.setString(3,ph.getText());s.setString(4,l.getText());s.setBoolean(5,av.isSelected());s.executeUpdate();showDonors();}catch(Exception ex){error(this,ex);}}
        JPanel pageWithActions(String label,Runnable action){JPanel p=new JPanel(new BorderLayout(0,12));p.setOpaque(false);JPanel top=new JPanel(new FlowLayout(FlowLayout.RIGHT));top.setOpaque(false);JButton b=button(label,BLUE);b.addActionListener(e->action.run());top.add(b);p.add(top,BorderLayout.NORTH);return p;}
        JPanel pageWithTable(String label,Runnable action,String sql){JPanel p=pageWithActions(label,action);p.add(tablePanel(sql),BorderLayout.CENTER);return p;}
    }

    static JPanel heroPanel() {
        JPanel p=new JPanel(new GridBagLayout());p.setBackground(NAVY);
        JLabel l=new JLabel("<html><div style='text-align:center'><font color='#8fb3ff' size='6'>✚</font><br><font color='white' size='6'><b>SMART<br>EMERGENCY</b></font><br><font color='#b8c7dc'>Resource coordination made simpler</font></div></html>");
        p.add(l);return p;
    }
    static void field(JPanel p,String label,JComponent input){JLabel l=new JLabel(label);l.setForeground(TEXT);l.setFont(new Font("Segoe UI",Font.BOLD,12));l.setAlignmentX(Component.LEFT_ALIGNMENT);input.setMaximumSize(new Dimension(Integer.MAX_VALUE,38));input.setPreferredSize(new Dimension(260,38));p.add(l);p.add(Box.createVerticalStrut(6));p.add(input);p.add(Box.createVerticalStrut(15));}
    static JButton button(String text,Color color){JButton b=new JButton(text);b.setBackground(color);b.setForeground(color.equals(BLUE)?Color.WHITE:TEXT);b.setFocusPainted(false);b.setFont(new Font("Segoe UI",Font.BOLD,13));b.setBorder(new EmptyBorder(11,18,11,18));return b;}
    static JPanel formPanel(String[] labels,JComponent[] fields){JPanel p=new JPanel(new GridLayout(labels.length,2,10,10));for(int i=0;i<labels.length;i++){p.add(new JLabel(labels[i]));p.add(fields[i]);}return p;}
    static void styleTable(JTable t){t.setRowHeight(29);t.setFont(new Font("Segoe UI",Font.PLAIN,12));t.getTableHeader().setFont(new Font("Segoe UI",Font.BOLD,12));t.setFillsViewportHeight(true);t.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);}
    static void error(Component parent,Exception ex){ex.printStackTrace();JOptionPane.showMessageDialog(parent,"Operation failed: "+ex.getMessage(),"Error",JOptionPane.ERROR_MESSAGE);}
}
