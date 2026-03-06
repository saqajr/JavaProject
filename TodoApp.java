import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.text.SimpleDateFormat;
import java.text.ParseException;
import java.io.FileReader;
import java.io.FileWriter;
import com.google.gson.JsonObject;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
/* =========================
   1. Core Task Class
   ========================= */
class Task {
    // static field to generate unique IDs (Static Members concept)
    private static int idCounter = 1 ;
    // Encapsulation (Private Fields)
    private int id;
    private String title;
    private String description;
    private Date dueDate;
    private String priority; // High / Medium / Low
    private String status;   // Pending / Done / OVERDUE

    // Constructor
    public Task(String title, String description, Date dueDate, String priority) {
        this.id = idCounter++;
        this.title = title;
        this.description = description;
        this.dueDate = dueDate;
        this.priority = priority;
        this.status = "Pending";
    }

    // Getters and Setters (Encapsulation)
    public int getId() { return id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Date getDueDate() { return dueDate; }
    public void setDueDate(Date dueDate) { this.dueDate = dueDate; }
    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    /**
     * Demonstrates Integer.parseInt() Wrapper class casting concept.
     */
    public int getPriorityOrder() {
        if ("High".equals(priority)) return Integer.parseInt("1");
        else if ("Medium".equals(priority)) return Integer.parseInt("2");
        else return Integer.parseInt("3");
    }
}

/* =========================
   2. Main Application
   ========================= */
public class TodoApp extends JFrame {

    // Shared task list (Data Storage)
    private final List<Task> taskList = new ArrayList<>();
    private final SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm");
    
    private final Gson gson = new GsonBuilder().setDateFormat("yyyy-MM-dd HH:mm").create();

    // GUI components
    private TaskPanel taskPanel;
    private JLabel statusBar;

    // Static app settings (Static Members concept)
    private static final String APP_TITLE = "Todo List with Reminder";
    private static final Color TOOLBAR_BG = new Color(40, 44, 52);
    private static final Color TOOLBAR_FG = Color.WHITE;

    public TodoApp() {
        super(APP_TITLE);
        buildUI();
        loadTasks();
        startReminderThread();
        setVisible(true);
    }

    private void buildUI() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(780, 560);
        setMinimumSize(new Dimension(620, 400));
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        // 1. Top Toolbar (JPanel)
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        toolbar.setBackground(TOOLBAR_BG);
      
        add(toolbar, BorderLayout.NORTH);

        // 2. Task Display Panel (Custom JPanel with paintComponent)
        taskPanel = new TaskPanel();
        taskPanel.setPreferredSize(new Dimension(760, 400));
        
        // Mouse listener for row selection
        taskPanel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int idx = (e.getY() - 50) / 70; // Header height 50, row height 70
                if (idx >= 0 && idx < taskList.size()) {
                    taskPanel.setSelectedIndex(idx);
                    updateStatusBar();
                }
            }
        });

        JScrollPane scrollPane = new JScrollPane(taskPanel);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        add(scrollPane, BorderLayout.CENTER);

        // 3. Button Panel (JPanel)
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 10));
        buttonPanel.setBackground(new Color(245, 246, 250));
        
        // Buttons (JButton)
        JButton addBtn = makeButton("＋  Add Task", new Color(40, 167, 69));
        JButton editBtn = makeButton("✏  Edit", new Color(0, 123, 255));
        JButton doneBtn = makeButton("✔  Mark Done", new Color(108, 117, 125));
        JButton deleteBtn = makeButton("✕  Delete", new Color(220, 53, 69));

        buttonPanel.add(addBtn);
        buttonPanel.add(editBtn);
        buttonPanel.add(doneBtn);
        buttonPanel.add(deleteBtn);
        
        // 4. Status Bar
        statusBar = new JLabel("  Ready — select a task to act on it.");
        statusBar.setFont(new Font("SansSerif", Font.PLAIN, 12));
        statusBar.setForeground(new Color(100, 100, 110));
        statusBar.setBorder(new EmptyBorder(4, 12, 4, 12));
        
        JPanel southPanel = new JPanel(new BorderLayout());
        southPanel.add(buttonPanel, BorderLayout.CENTER);
        southPanel.add(statusBar, BorderLayout.SOUTH);
        add(southPanel, BorderLayout.SOUTH);

        // Event Handling (Anonymous Inner Classes implementing ActionListener - Delegation Model)
        addBtn.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                showTaskDialog(null);
            }
        });

        editBtn.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                int idx = taskPanel.getSelectedIndex();
                System.out.println("Edit button clicked. Selected index: " + idx);
                System.out.println("Editing Task "+getTaskById(taskList.get(idx).getId()).getTitle());
                if (idx >= 0 && idx < taskList.size()) {
                    showTaskDialog(taskList.get(idx));
                } else {
                    JOptionPane.showMessageDialog(TodoApp.this, "Please select a task to edit.");
                }
            }
        });

        doneBtn.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                int idx = taskPanel.getSelectedIndex();
                if (idx >= 0 && idx < taskList.size()) {
                    Task task = taskList.get(idx);
                    if (!"Done".equals(task.getStatus())) {
                        task.setStatus("Done");
                        taskPanel.repaint();
                        setStatus("\"" + task.getTitle() + "\" marked as Done ✔");
                    }
                } else {
                    JOptionPane.showMessageDialog(TodoApp.this, "Please select a task.");
                }
            }
        });

        deleteBtn.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                int idx = taskPanel.getSelectedIndex();
                System.out.println("Delete button clicked. Selected index: " + idx);
                if (idx >= 0 && idx < taskList.size()) {
                    int confirm = JOptionPane.showConfirmDialog(TodoApp.this, "Delete this task?", "Confirm", JOptionPane.YES_NO_OPTION);
                    if (confirm == JOptionPane.YES_OPTION) {
                      
                        setStatus("Task deleted.");   
                        Task taskDelete = taskList.get(idx);  
                          
                        saveTask(taskDelete.getId(), taskDelete, 3); // save deletion to file 
                        taskList.remove(idx);
                        taskPanel.setSelectedIndex(-1);
                        taskPanel.repaint();
                    }
                } else {
                    JOptionPane.showMessageDialog(TodoApp.this, "Please select a task to delete.");
                }
            }
        });
    }

    private void showTaskDialog(Task existingTask) {
        TaskDialog dialog = new TaskDialog(this, existingTask);
        dialog.setVisible(true);

        if (dialog.isConfirmed()) {
            Task result = dialog.getResult();
            if (existingTask == null) {
                taskList.add(result);
                setStatus("Task added.");
            } else {
                setStatus("Task updated.");
            }
            taskPanel.repaint();
        }
    }
    class TaskDialog extends JDialog {
        private JTextField titleField;
        private JTextArea descArea;
        private JTextField dateField;
        private JComboBox<String> priorityCombo;
        private boolean confirmed = false;
        private Task resultTask;
        private final SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm");

        public TaskDialog(JFrame parent, Task existing) {
            super(parent, existing == null ? "Add Task" : "Edit Task", true);
            setLayout(new BorderLayout());
            setSize(400, 300);
            setLocationRelativeTo(parent);

            JPanel formPanel = new JPanel(new GridLayout(4, 2, 10, 10));
            formPanel.setBorder(new EmptyBorder(20, 20, 20, 20));

            formPanel.add(new JLabel("Title:"));
            titleField = new JTextField(existing != null ? existing.getTitle() : "");
            formPanel.add(titleField);

            formPanel.add(new JLabel("Description:"));
            descArea = new JTextArea(existing != null ? existing.getDescription() : "");
            formPanel.add(new JScrollPane(descArea));

            formPanel.add(new JLabel("Due Date (yyyy-MM-dd HH:mm):"));
            dateField = new JTextField(existing != null && existing.getDueDate() != null ? sdf.format(existing.getDueDate()) : "yyyy-MM-dd HH:mm");
            formPanel.add(dateField);

            formPanel.add(new JLabel("Priority:"));
            priorityCombo = new JComboBox<>(new String[]{"High", "Medium", "Low"});
            if (existing != null) priorityCombo.setSelectedItem(existing.getPriority());
            formPanel.add(priorityCombo);

            JButton saveBtn = new JButton("Save");
            saveBtn.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    try {
                        String title = titleField.getText().trim();
                        String desc = descArea.getText().trim();
                        Date dueDate = sdf.parse(dateField.getText().trim());
                        String priority = (String) priorityCombo.getSelectedItem();

                        if (title.isEmpty()) throw new Exception("Title required");

                        if (existing == null) {
                            // create new task and add to list after confirm
                            resultTask = new Task(title, desc, dueDate, priority);
                            saveTask(resultTask.getId(), resultTask, 1);
                            
                            System.out.println("New Task Created: " + resultTask.getTitle() + " with ID: " + resultTask.getId() + "" + " and Due Date: " + sdf.format(resultTask.getDueDate()) );
                            System.out.println("Saving new task to file...");
                            System.out.println("Task List Size: " + taskList.size());
                          


                        } else {
                            // we need to mark which field change
                            Task existingTask = getTaskById(existing.getId());
                            existingTask.setStatus(existing.getStatus());
                            existingTask.setTitle(title);
                            existingTask.setDescription(desc);
                            existingTask.setDueDate(dueDate);
                            existingTask.setPriority(priority);

                            resultTask = existingTask;
                            saveTask(existingTask.getId(), existingTask, 2);
                            System.out.println("Task Updated: " + existingTask.getTitle() + " with ID: " + existingTask.getId() + "" + " and Due Date: " + sdf.format(existingTask.getDueDate()) );
                            System.out.println("Saving updated task to file...");
                        }
                        confirmed = true;
                        dispose();



                        // after confirm we need to update this task in the task list and repaint the task panel to reflect changes
                    } catch (ParseException ex) {
                        JOptionPane.showMessageDialog(TaskDialog.this, "Invalid date format!");
                    } catch (Exception ex) {
                        JOptionPane.showMessageDialog(TaskDialog.this, ex.getMessage());
                    }
                }
            });

            add(formPanel, BorderLayout.CENTER);
            add(saveBtn, BorderLayout.SOUTH);
        }

        public boolean isConfirmed() { return confirmed; }
        public Task getResult() { return resultTask; }
    }

    private void loadTasks() {
        try
            {
                /// replace tis to read and write to and from a json file with I/O streams and file handlers

                FileReader reader = new FileReader("tasks.json"); // reads the file
                JsonObject tasks = JsonParser.parseReader(reader).getAsJsonObject(); // Gson parses it
                JsonArray tasksArray = tasks.getAsJsonArray("tasks");


                if (tasksArray != null) {
                    for (JsonElement taskElement : tasksArray) {
                        JsonObject taskObj = taskElement.getAsJsonObject();
                        String title = taskObj.get("title").getAsString();
                        String description = taskObj.get("description").getAsString();
                        Date dueDate = sdf.parse(taskObj.get("dueDate").getAsString());
                        String priority = taskObj.get("priority").getAsString();
                        String status = taskObj.get("status").getAsString();
                        int id = taskObj.get("id").getAsInt();
                        Task task = new Task( title, description, dueDate, priority);
                        task.setStatus(status);
                        taskList.add(task);
                    }
                }
                taskPanel.repaint();
            }
        catch  (Exception e)
            {
                System.out.println("Error loading tasks: " + e.getMessage());
            }
        

    }
    
    private Task getTaskById(int id) {
        for (Task task : taskList) {
            if (task.getId() == id) {
                System.out.println("Task found: " + task.getTitle());
                return task;
            }
        }
        System.out.println("Task with ID " + id + " not found.");
        return null;
    }

    private void saveTask(int id, Task updatedTask , int operation) {
        try (FileReader reader = new FileReader("tasks.json")) {

            JsonObject tasks = JsonParser.parseReader(reader).getAsJsonObject();
            JsonArray tasksArray = tasks.getAsJsonArray("tasks");

            int index = -1;

            switch (operation) {
                case 1 :
                    {
                        // Add new task
                        JsonObject newTaskJson = gson.toJsonTree(updatedTask).getAsJsonObject();
                        tasksArray.add(newTaskJson);
                        System.out.println("Adding new task to file...");

                        break;
                    }

                case 2 :
                    {
                        // Update existing task
                        for (int i = 0; i < tasksArray.size(); i++) {
                            JsonObject taskObj = tasksArray.get(i).getAsJsonObject();
                            if (taskObj.get("id").getAsInt() == id) {
                                index = i;
                                break;
                            }
                        }

                        if (index != -1) {
                            JsonObject updatedJson = gson.toJsonTree(updatedTask).getAsJsonObject();
                            tasksArray.set(index, updatedJson);
                        }

                        System.out.println("Updating existing task in file...");

                        break;
                    }
                    
                case 3 :
                    {
                    // Delete task

                    System.out.println("Index to delete: " + index);
                    System.out.println("ID to delete: " + id);
                    for (int i = 0; i < tasksArray.size(); i++) {
                        JsonObject taskObj = tasksArray.get(i).getAsJsonObject();
                        if (taskObj.get("id").getAsInt() == id) {
                            index = i;
                            break;
                        }
                    }
                   

                    if (index != -1) {
                        tasksArray.remove(index);
                    }
                    System.out.println("Deleting task from file...");
                    break;
                }
            }

            try (FileWriter writer = new FileWriter("tasks.json")) {
                new Gson().toJson(tasks, writer);
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }


    private void startReminderThread() {
        // Multi-Threaded Reminder System (implementing Runnable)
        Thread thread = new Thread(new ReminderSystem());
        thread.setDaemon(true);
        thread.start();
    }

    private JButton makeButton(String label, Color bg) {
        JButton btn = new JButton(label);
        btn.setFont(new Font("SansSerif", Font.BOLD, 13));
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setOpaque(true);
        btn.setBorderPainted(false);
        btn.setPreferredSize(new Dimension(140, 36));
        return btn;
    }

    private void setStatus(String msg) {
        statusBar.setText("  " + msg);
    }

    private void updateStatusBar() {
        int idx = taskPanel.getSelectedIndex();
        if (idx >= 0 && idx < taskList.size()) {
            Task t = taskList.get(idx);
            setStatus("Selected: \"" + t.getTitle() + "\"  [" + t.getStatus() + "]");
        }
    }

    /* =========================
       Custom JPanel for Drawing Tasks
       ========================= */
    class TaskPanel extends JPanel {
        private int selectedIndex = -1;
        private final SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy HH:mm");

        public void setSelectedIndex(int idx) { this.selectedIndex = idx; repaint(); }
        public int getSelectedIndex() { return selectedIndex; }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int width = getWidth();
            // Header
            g2.setColor(new Color(40, 44, 52));
            g2.fillRect(0, 0, width, 50);
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("SansSerif", Font.BOLD, 16));
            g2.drawString("📋  My Tasks", 20, 32);

            // Draw Tasks
            int y = 50;
            for (int i = 0; i < taskList.size(); i++) {
                Task task = taskList.get(i);
                
                // Row Background
                if (i == selectedIndex) g2.setColor(new Color(210, 225, 255));
                else if ("OVERDUE".equals(task.getStatus())) g2.setColor(new Color(255, 235, 235));
                else g2.setColor(i % 2 == 0 ? new Color(240, 242, 248) : new Color(250, 250, 252));
                
                g2.fillRect(0, y, width, 70);
                g2.setColor(new Color(210, 213, 220));
                g2.drawLine(0, y + 69, width, y + 69);

                // Title - Overdue Highlighting (g.setColor(Color.RED))
                g2.setFont(new Font("SansSerif", Font.BOLD, 14));
                if ("OVERDUE".equals(task.getStatus())) g2.setColor(Color.RED);
                else if ("Done".equals(task.getStatus())) g2.setColor(Color.GRAY);
                else g2.setColor(Color.BLACK);
                g2.drawString(task.getTitle(), 30, y + 25);

                // Details
                g2.setFont(new Font("SansSerif", Font.PLAIN, 12));
                g2.setColor(new Color(100, 100, 115));
                g2.drawString(task.getDescription(), 30, y + 42);
                g2.drawString("Due: " + sdf.format(task.getDueDate()) + " | Priority: " + task.getPriority() + " | Status: " + task.getStatus(), 30, y + 58);

                y += 70;
            }
            setPreferredSize(new Dimension(width, 50 + taskList.size() * 70));
            revalidate();
        }
    }

    /* =========================
       3. Multi-Threaded Reminder System
       ========================= */
    class ReminderSystem implements Runnable {
        public void run() {
            while (true) { // while(true) loop
                try {
                    Date now = new Date();
                    boolean changed = false;
                    synchronized (taskList) {
                        for (Task task : taskList) {
                            // If past dueDate and status isn't "Done", set "OVERDUE"
                            if (!"Done".equals(task.getStatus()) && task.getDueDate() != null && now.after(task.getDueDate())) {
                                if (!"OVERDUE".equals(task.getStatus())) {
                                    task.setStatus("OVERDUE");
                                    changed = true;
                                }
                            }
                        }
                    }
                    if (changed) taskPanel.repaint(); // Call repaint() after status update
                    
                    Thread.sleep(60000); // Check every minute (60,000 milliseconds)
                } catch (InterruptedException e) { // try-catch for InterruptedException
                    System.out.println("Reminder system interrupted.");
                    break;
                }
            }
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            public void run() {
                new TodoApp();
            }
        });
    }
}
