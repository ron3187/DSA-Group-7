package gui;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.sql.SQLException;
import java.time.LocalDate;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.table.DefaultTableModel;
import model.User;
import model.Workout;
import service.WorkoutService;

/** Workout log: add, update, delete, binary-search by name, sort by calories. */
public class WorkoutPanel extends JPanel implements ActionListener, ListSelectionListener {

    private final User currentUser;
    private final boolean isAdmin;
    private final WorkoutService service = new WorkoutService();

    private JTextField txtUserId, txtName, txtDuration, txtCalories, txtDate, txtSearch;
    private JButton btnAdd, btnUpdate, btnDelete, btnClear;
    private JButton btnSearch, btnShowAll, btnSortName, btnSortCalories;
    private JLabel lblStatus;
    private JTable table;
    private DefaultTableModel model;
    private int selectedId = -1;

    public WorkoutPanel(User currentUser) {
        this.currentUser = currentUser;
        this.isAdmin = currentUser.isAdmin();
        setLayout(null);

        add(GuiUtil.makeLabel("User ID", 15, 15, 80, 22));
        txtUserId = GuiUtil.makeField(15, 40, 80, 30);
        add(txtUserId);

        add(GuiUtil.makeLabel("Workout Name", 110, 15, 200, 22));
        txtName = GuiUtil.makeField(110, 40, 220, 30);
        add(txtName);

        add(GuiUtil.makeLabel("Duration (min)", 345, 15, 110, 22));
        txtDuration = GuiUtil.makeField(345, 40, 110, 30);
        add(txtDuration);

        add(GuiUtil.makeLabel("Calories Burned", 470, 15, 130, 22));
        txtCalories = GuiUtil.makeField(470, 40, 130, 30);
        add(txtCalories);

        add(GuiUtil.makeLabel("Date (yyyy-mm-dd)", 615, 15, 150, 22));
        txtDate = GuiUtil.makeField(615, 40, 150, 30);
        add(txtDate);

        btnAdd = GuiUtil.makeButton("Add Workout", 15, 85, 140, 36, this);
        btnUpdate = GuiUtil.makeButton("Update Selected", 165, 85, 170, 36, this);
        btnDelete = GuiUtil.makeButton("Delete Selected", 345, 85, 170, 36, this);
        btnClear = GuiUtil.makeButton("Clear Form", 525, 85, 130, 36, this);
        add(btnAdd);
        add(btnUpdate);
        add(btnDelete);
        add(btnClear);

        add(GuiUtil.makeLabel("Search by exact name (binary search)", 15, 135, 300, 22));
        txtSearch = GuiUtil.makeField(15, 160, 260, 30);
        add(txtSearch);
        btnSearch = GuiUtil.makeButton("Search", 285, 158, 110, 34, this);
        btnShowAll = GuiUtil.makeButton("Show All", 405, 158, 110, 34, this);
        btnSortName = GuiUtil.makeButton("Sort by Name", 525, 158, 140, 34, this);
        btnSortCalories = GuiUtil.makeButton("Sort by Calories", 675, 158, 170, 34, this);
        add(btnSearch);
        add(btnShowAll);
        add(btnSortName);
        add(btnSortCalories);

        lblStatus = GuiUtil.makeLabel(" ", 15, 205, 860, 24);
        add(lblStatus);

        model = GuiUtil.makeModel(new String[] { "ID", "User", "Workout", "Duration (min)", "Calories Burned", "Date" });
        table = GuiUtil.makeTable(model);
        table.getSelectionModel().addListSelectionListener(this);
        add(GuiUtil.makeScroll(table, 15, 235, 860, 395));

        clearForm();
    }

    // ---------------------------------------------------------------- buttons
    @Override
    public void actionPerformed(ActionEvent e) {
        Object src = e.getSource();
        try {
            if (src == btnAdd) {
                service.addWorkout(readForm());
                refreshTable();
                clearForm();
                lblStatus.setText("Workout added.");
            } else if (src == btnUpdate) {
                if (selectedId < 0) {
                    GuiUtil.showError(this, "Select a row in the table first, then press Update Selected.");
                    return;
                }
                Workout w = readForm();
                w.setWorkoutId(selectedId);
                service.updateWorkout(w);
                refreshTable();
                clearForm();
                lblStatus.setText("Workout updated.");
            } else if (src == btnDelete) {
                if (selectedId < 0) {
                    GuiUtil.showError(this, "Select a row in the table first, then press Delete Selected.");
                    return;
                }
                if (GuiUtil.confirm(this, "Delete the selected workout?")) {
                    service.deleteWorkout(selectedId);
                    refreshTable();
                    clearForm();
                    lblStatus.setText("Workout deleted.");
                }
            } else if (src == btnClear) {
                clearForm();
                lblStatus.setText(" ");
            } else if (src == btnSearch) {
                Workout[] found = service.searchByName(viewUserId(), txtSearch.getText());
                fillTable(found);
                if (found.length == 0) {
                    lblStatus.setText("No workout named \"" + txtSearch.getText().trim() + "\" was found.");
                } else {
                    lblStatus.setText("Binary search found " + found.length + " workout(s).");
                }
            } else if (src == btnShowAll) {
                txtSearch.setText("");
                refreshTable();
                lblStatus.setText("Showing all workouts (newest first).");
            } else if (src == btnSortName) {
                fillTable(service.sortedByName(viewUserId()));
                lblStatus.setText("Sorted by name (A-Z) with bubble sort.");
            } else if (src == btnSortCalories) {
                fillTable(service.sortedByCalories(viewUserId()));
                lblStatus.setText("Sorted by calories burned (highest first) with bubble sort.");
            }
        } catch (NumberFormatException ex) {
            GuiUtil.showError(this, "Please enter whole numbers for User ID, Duration and Calories Burned.");
        } catch (IllegalArgumentException ex) {
            GuiUtil.showError(this, ex.getMessage());
        } catch (SQLException ex) {
            GuiUtil.showError(this, "Database error: " + ex.getMessage());
        }
    }

    // --------------------------------------------- click a row -> fill the form
    @Override
    public void valueChanged(ListSelectionEvent e) {
        if (e.getValueIsAdjusting()) {
            return;
        }
        int row = table.getSelectedRow();
        if (row < 0) {
            return;
        }
        selectedId = Integer.parseInt(model.getValueAt(row, 0).toString());
        txtUserId.setText(model.getValueAt(row, 1).toString());
        txtName.setText(model.getValueAt(row, 2).toString());
        txtDuration.setText(model.getValueAt(row, 3).toString());
        txtCalories.setText(model.getValueAt(row, 4).toString());
        txtDate.setText(model.getValueAt(row, 5).toString());
        lblStatus.setText("Row selected. Edit the fields and press Update Selected.");
    }

    // ---------------------------------------------------------------- helpers
    public void refreshTable() {
        try {
            fillTable(service.getWorkouts(viewUserId()));
        } catch (SQLException ex) {
            GuiUtil.showError(this, "Cannot load workouts: " + ex.getMessage());
        }
    }

    private void fillTable(Workout[] list) {
        model.setRowCount(0);
        for (int i = 0; i < list.length; i++) {
            Workout w = list[i];
            model.addRow(new Object[] { w.getWorkoutId(), w.getUserId(), w.getName(),
                    w.getDuration(), w.getCaloriesBurned(), w.getDate() });
        }
    }

    /** -1 = every user (admin), otherwise only the logged-in member's rows. */
    private int viewUserId() {
        return isAdmin ? -1 : currentUser.getId();
    }

    private Workout readForm() {
        int userId = isAdmin ? Integer.parseInt(txtUserId.getText().trim()) : currentUser.getId();
        String name = txtName.getText().trim();
        int duration = Integer.parseInt(txtDuration.getText().trim());
        int calories = Integer.parseInt(txtCalories.getText().trim());
        String date = txtDate.getText().trim();
        return new Workout(0, userId, name, duration, calories, date);
    }

    private void clearForm() {
        selectedId = -1;
        table.clearSelection();
        txtUserId.setText(String.valueOf(currentUser.getId()));
        txtUserId.setEditable(isAdmin);
        txtName.setText("");
        txtDuration.setText("");
        txtCalories.setText("");
        txtDate.setText(LocalDate.now().toString());
    }
}
/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.fitness_tracker_app.gui;

/**
 *
 * @author Gabrielle
 */

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class WorkoutPanel extends JPanel {
    private JTextField txtWorkoutId, txtName, txtDuration, txtCaloriesBurned;
    private JTextField txtSearchId;
    private JButton btnAddWorkout, btnSearch;
    private JTextArea displayArea;

    private final List<WorkoutItem> workoutList = new ArrayList<>();

    public static class WorkoutItem {
        public String id, name, duration, calories;

        WorkoutItem(String id, String name, String duration, String calories) {
            this.id = id;
            this.name = name;
            this.duration = duration;
            this.calories = calories;
        }
    }

    public WorkoutPanel() {
        setLayout(new BorderLayout(10, 10));

        JPanel formPanel = new JPanel(new GridLayout(4, 2, 5, 5));
        formPanel.setBorder(BorderFactory.createTitledBorder("Log Workout"));

        formPanel.add(new JLabel("Workout ID:"));
        txtWorkoutId = new JTextField();
        formPanel.add(txtWorkoutId);

        formPanel.add(new JLabel("Workout Name:"));
        txtName = new JTextField();
        formPanel.add(txtName);

        formPanel.add(new JLabel("Duration (mins):"));
        txtDuration = new JTextField();
        formPanel.add(txtDuration);

        formPanel.add(new JLabel("Calories Burned:"));
        txtCaloriesBurned = new JTextField();
        formPanel.add(txtCaloriesBurned);

        JPanel topContainer = new JPanel(new BorderLayout());
        topContainer.add(formPanel, BorderLayout.CENTER);

        btnAddWorkout = new JButton("Add Workout");
        topContainer.add(btnAddWorkout, BorderLayout.SOUTH);
        add(topContainer, BorderLayout.NORTH);

        displayArea = new JTextArea();
        displayArea.setEditable(false);
        add(new JScrollPane(displayArea), BorderLayout.CENTER);

        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        searchPanel.setBorder(BorderFactory.createTitledBorder("Find Workout"));
        searchPanel.add(new JLabel("Workout ID:"));
        txtSearchId = new JTextField(10);
        searchPanel.add(txtSearchId);

        btnSearch = new JButton("Search");
        searchPanel.add(btnSearch);
        add(searchPanel, BorderLayout.SOUTH);

        btnAddWorkout.addActionListener(e -> addWorkout());
        btnSearch.addActionListener(e -> searchWorkout());
    }

    public List<WorkoutItem> getWorkoutList() {
        return workoutList;
    }

    private void addWorkout() {
        String id = txtWorkoutId.getText().trim();
        String name = txtName.getText().trim();
        String duration = txtDuration.getText().trim();
        String calories = txtCaloriesBurned.getText().trim();

        if (id.isEmpty() || name.isEmpty() || duration.isEmpty() || calories.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please fill in all workout fields.", "Input Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        for (WorkoutItem item : workoutList) {
            if (item.id.equalsIgnoreCase(id)) {
                JOptionPane.showMessageDialog(this, "Workout ID '" + id + "' already exists!", "Duplicate ID", JOptionPane.ERROR_MESSAGE);
                return;
            }
        }

        workoutList.add(new WorkoutItem(id, name, duration, calories));
        displayArea.append("Logged Workout -> ID: " + id + " | Name: " + name + " | Duration: " + duration + " mins | Calories: " + calories + " kcal\n");

        txtWorkoutId.setText("");
        txtName.setText("");
        txtDuration.setText("");
        txtCaloriesBurned.setText("");
    }

    private void searchWorkout() {
        String searchId = txtSearchId.getText().trim();

        if (searchId.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter a Workout ID to search.", "Input Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        WorkoutItem foundItem = null;
        for (WorkoutItem item : workoutList) {
            if (item.id.equalsIgnoreCase(searchId)) {
                foundItem = item;
                break;
            }
        }

        if (foundItem != null) {
            displayArea.append("[Search Result] Found -> ID: " + foundItem.id 
                + " | Name: " + foundItem.name 
                + " | Duration: " + foundItem.duration + " mins" 
                + " | Calories: " + foundItem.calories + " kcal\n");
        } else {
            JOptionPane.showMessageDialog(this, "Workout ID '" + searchId + "' not found!", "Search Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
