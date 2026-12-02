package gui;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.sql.SQLException;
import java.time.LocalDate;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.table.DefaultTableModel;
import model.Meal;
import model.User;
import service.MealService;

/** Meal log: add, update, delete, binary-search by name, sort by nutritional content. */
public class MealPanel extends JPanel implements ActionListener, ListSelectionListener {

    private final User currentUser;
    private final boolean isAdmin;
    private final MealService service = new MealService();

    private JTextField txtUserId, txtName, txtCalories, txtProtein, txtCarbs, txtFat, txtInfo, txtDate, txtSearch;
    private JComboBox<String> cmbSort;
    private JButton btnAdd, btnUpdate, btnDelete, btnClear;
    private JButton btnSearch, btnShowAll, btnSort;
    private JLabel lblStatus;
    private JTable table;
    private DefaultTableModel model;
    private int selectedId = -1;

    public MealPanel(User currentUser) {
        this.currentUser = currentUser;
        this.isAdmin = currentUser.isAdmin();
        setLayout(null);

        add(GuiUtil.makeLabel("User ID", 15, 15, 80, 22));
        txtUserId = GuiUtil.makeField(15, 40, 80, 30);
        add(txtUserId);

        add(GuiUtil.makeLabel("Meal Name", 110, 15, 200, 22));
        txtName = GuiUtil.makeField(110, 40, 220, 30);
        add(txtName);

        add(GuiUtil.makeLabel("Calories", 345, 15, 100, 22));
        txtCalories = GuiUtil.makeField(345, 40, 100, 30);
        add(txtCalories);

        add(GuiUtil.makeLabel("Protein (g)", 460, 15, 90, 22));
        txtProtein = GuiUtil.makeField(460, 40, 90, 30);
        add(txtProtein);

        add(GuiUtil.makeLabel("Carbs (g)", 565, 15, 90, 22));
        txtCarbs = GuiUtil.makeField(565, 40, 90, 30);
        add(txtCarbs);

        add(GuiUtil.makeLabel("Fat (g)", 670, 15, 90, 22));
        txtFat = GuiUtil.makeField(670, 40, 90, 30);
        add(txtFat);

        add(GuiUtil.makeLabel("Nutritional Info (notes)", 15, 80, 300, 22));
        txtInfo = GuiUtil.makeField(15, 105, 440, 30);
        add(txtInfo);

        add(GuiUtil.makeLabel("Date (yyyy-mm-dd)", 470, 80, 150, 22));
        txtDate = GuiUtil.makeField(470, 105, 150, 30);
        add(txtDate);

        btnAdd = GuiUtil.makeButton("Add Meal", 15, 150, 130, 36, this);
        btnUpdate = GuiUtil.makeButton("Update Selected", 155, 150, 170, 36, this);
        btnDelete = GuiUtil.makeButton("Delete Selected", 335, 150, 170, 36, this);
        btnClear = GuiUtil.makeButton("Clear Form", 515, 150, 130, 36, this);
        add(btnAdd);
        add(btnUpdate);
        add(btnDelete);
        add(btnClear);

        txtSearch = GuiUtil.makeField(15, 200, 230, 32);
        add(txtSearch);
        btnSearch = GuiUtil.makeButton("Search Name", 255, 199, 150, 34, this);
        btnShowAll = GuiUtil.makeButton("Show All", 415, 199, 100, 34, this);
        add(btnSearch);
        add(btnShowAll);

        cmbSort = new JComboBox<String>(new String[] {
                "Calories (low to high)", "Calories (high to low)", "Protein (high to low)",
                "Carbs (low to high)", "Fat (low to high)", "Name (A-Z)" });
        cmbSort.setBounds(525, 200, 220, 32);
        cmbSort.setFont(GuiUtil.FIELD_FONT);
        add(cmbSort);
        btnSort = GuiUtil.makeButton("Sort", 755, 199, 100, 34, this);
        add(btnSort);

        lblStatus = GuiUtil.makeLabel(" ", 15, 240, 860, 24);
        add(lblStatus);

        model = GuiUtil.makeModel(new String[] { "ID", "User", "Meal", "Calories", "Protein", "Carbs", "Fat", "Info", "Date" });
        table = GuiUtil.makeTable(model);
        table.getSelectionModel().addListSelectionListener(this);
        add(GuiUtil.makeScroll(table, 15, 270, 860, 360));

        clearForm();
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        Object src = e.getSource();
        try {
            if (src == btnAdd) {
                service.addMeal(readForm());
                refreshTable();
                clearForm();
                lblStatus.setText("Meal added.");
            } else if (src == btnUpdate) {
                if (selectedId < 0) {
                    GuiUtil.showError(this, "Select a row in the table first, then press Update Selected.");
                    return;
                }
                Meal m = readForm();
                m.setMealId(selectedId);
                service.updateMeal(m);
                refreshTable();
                clearForm();
                lblStatus.setText("Meal updated.");
            } else if (src == btnDelete) {
                if (selectedId < 0) {
                    GuiUtil.showError(this, "Select a row in the table first, then press Delete Selected.");
                    return;
                }
                if (GuiUtil.confirm(this, "Delete the selected meal?")) {
                    service.deleteMeal(selectedId);
                    refreshTable();
                    clearForm();
                    lblStatus.setText("Meal deleted.");
                }
            } else if (src == btnClear) {
                clearForm();
                lblStatus.setText(" ");
            } else if (src == btnSearch) {
                Meal[] found = service.searchByName(viewUserId(), txtSearch.getText());
                fillTable(found);
                if (found.length == 0) {
                    lblStatus.setText("No meal named \"" + txtSearch.getText().trim() + "\" was found.");
                } else {
                    lblStatus.setText("Binary search found " + found.length + " meal(s).");
                }
            } else if (src == btnShowAll) {
                txtSearch.setText("");
                refreshTable();
                lblStatus.setText("Showing all meals (newest first).");
            } else if (src == btnSort) {
                int mode = cmbSort.getSelectedIndex();
                fillTable(service.sortedMeals(viewUserId(), mode));
                lblStatus.setText("Sorted by " + cmbSort.getSelectedItem() + " with bubble sort.");
            }
        } catch (NumberFormatException ex) {
            GuiUtil.showError(this, "Please enter whole numbers for User ID, Calories, Protein, Carbs and Fat.");
        } catch (IllegalArgumentException ex) {
            GuiUtil.showError(this, ex.getMessage());
        } catch (SQLException ex) {
            GuiUtil.showError(this, "Database error: " + ex.getMessage());
        }
    }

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
        txtCalories.setText(model.getValueAt(row, 3).toString());
        txtProtein.setText(model.getValueAt(row, 4).toString());
        txtCarbs.setText(model.getValueAt(row, 5).toString());
        txtFat.setText(model.getValueAt(row, 6).toString());
        txtInfo.setText(model.getValueAt(row, 7).toString());
        txtDate.setText(model.getValueAt(row, 8).toString());
        lblStatus.setText("Row selected. Edit the fields and press Update Selected.");
    }

    public void refreshTable() {
        try {
            fillTable(service.getMeals(viewUserId()));
        } catch (SQLException ex) {
            GuiUtil.showError(this, "Cannot load meals: " + ex.getMessage());
        }
    }

    private void fillTable(Meal[] list) {
        model.setRowCount(0);
        for (int i = 0; i < list.length; i++) {
            Meal m = list[i];
            model.addRow(new Object[] { m.getMealId(), m.getUserId(), m.getName(), m.getCalories(),
                    m.getProtein(), m.getCarbs(), m.getFat(), m.getNutritionalInfo(), m.getDate() });
        }
    }

    private int viewUserId() {
        return isAdmin ? -1 : currentUser.getId();
    }

    private Meal readForm() {
        int userId = isAdmin ? Integer.parseInt(txtUserId.getText().trim()) : currentUser.getId();
        return new Meal(0, userId, txtName.getText().trim(),
                Integer.parseInt(txtCalories.getText().trim()),
                Integer.parseInt(txtProtein.getText().trim()),
                Integer.parseInt(txtCarbs.getText().trim()),
                Integer.parseInt(txtFat.getText().trim()),
                txtInfo.getText().trim(), txtDate.getText().trim());
    }

    private void clearForm() {
        selectedId = -1;
        table.clearSelection();
        txtUserId.setText(String.valueOf(currentUser.getId()));
        txtUserId.setEditable(isAdmin);
        txtName.setText("");
        txtCalories.setText("");
        txtProtein.setText("0");
        txtCarbs.setText("0");
        txtFat.setText("0");
        txtInfo.setText("");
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
import java.util.Comparator;
import java.util.List;

public class MealPanel extends JPanel {
    private JTextField txtMealId, txtName, txtCalories, txtNutritionalInfo;
    private JTextField txtSearchId;
    private JButton btnAddMeal, btnSortMeals, btnSearch;
    private JTextArea displayArea;

    private final List<MealItem> mealList = new ArrayList<>();

    public static class MealItem {
        public String id, name, info;
        public int calories;

        MealItem(String id, String name, int calories, String info) {
            this.id = id;
            this.name = name;
            this.calories = calories;
            this.info = info;
        }
    }

    public MealPanel() {
        setLayout(new BorderLayout(10, 10));

        JPanel formPanel = new JPanel(new GridLayout(4, 2, 5, 5));
        formPanel.setBorder(BorderFactory.createTitledBorder("Track Meal"));

        formPanel.add(new JLabel("Meal ID:"));
        txtMealId = new JTextField();
        formPanel.add(txtMealId);

        formPanel.add(new JLabel("Meal Name:"));
        txtName = new JTextField();
        formPanel.add(txtName);

        formPanel.add(new JLabel("Calories:"));
        txtCalories = new JTextField();
        formPanel.add(txtCalories);

        formPanel.add(new JLabel("Nutritional Info:"));
        txtNutritionalInfo = new JTextField();
        formPanel.add(txtNutritionalInfo);

        JPanel buttonBar = new JPanel(new FlowLayout());
        btnAddMeal = new JButton("Add Meal");
        btnSortMeals = new JButton("Sort Meals");
        buttonBar.add(btnAddMeal);
        buttonBar.add(btnSortMeals);

        JPanel topContainer = new JPanel(new BorderLayout());
        topContainer.add(formPanel, BorderLayout.CENTER);
        topContainer.add(buttonBar, BorderLayout.SOUTH);
        add(topContainer, BorderLayout.NORTH);

        displayArea = new JTextArea();
        displayArea.setEditable(false);
        add(new JScrollPane(displayArea), BorderLayout.CENTER);

        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        searchPanel.setBorder(BorderFactory.createTitledBorder("Find Meal"));
        searchPanel.add(new JLabel("Meal ID:"));
        txtSearchId = new JTextField(10);
        searchPanel.add(txtSearchId);

        btnSearch = new JButton("Search");
        searchPanel.add(btnSearch);
        add(searchPanel, BorderLayout.SOUTH);

        btnAddMeal.addActionListener(e -> addMeal());
        btnSortMeals.addActionListener(e -> sortMeals());
        btnSearch.addActionListener(e -> searchMeal());
    }

    public List<MealItem> getMealList() {
        return mealList;
    }

    private void addMeal() {
        String id = txtMealId.getText().trim();
        String name = txtName.getText().trim();
        String calStr = txtCalories.getText().trim();
        String info = txtNutritionalInfo.getText().trim();

        if (id.isEmpty() || name.isEmpty() || calStr.isEmpty() || info.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please fill in all meal fields.", "Input Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int calories;
        try {
            calories = Integer.parseInt(calStr);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Calories must be a valid number.", "Input Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        for (MealItem item : mealList) {
            if (item.id.equalsIgnoreCase(id)) {
                JOptionPane.showMessageDialog(this, "Meal ID '" + id + "' already exists!", "Duplicate ID", JOptionPane.ERROR_MESSAGE);
                return;
            }
        }

        mealList.add(new MealItem(id, name, calories, info));
        displayArea.append("Logged Meal -> ID: " + id + " | Name: " + name + " | Calories: " + calories + " kcal | Info: " + info + "\n");

        txtMealId.setText("");
        txtName.setText("");
        txtCalories.setText("");
        txtNutritionalInfo.setText("");
    }

    private void sortMeals() {
        if (mealList.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No meals added yet to sort.", "Sort Warning", JOptionPane.WARNING_MESSAGE);
            return;
        }

        mealList.sort(Comparator.comparingInt(m -> m.calories));
        displayArea.append("\n--- Meals Sorted by Calories (Ascending) ---\n");
        for (MealItem item : mealList) {
            displayArea.append("ID: " + item.id + " | Name: " + item.name + " | Calories: " + item.calories + " kcal | Info: " + item.info + "\n");
        }
        displayArea.append("---------------------------------------------\n\n");
    }

    private void searchMeal() {
        String searchId = txtSearchId.getText().trim();

        if (searchId.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter a Meal ID to search.", "Input Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        MealItem foundItem = null;
        for (MealItem item : mealList) {
            if (item.id.equalsIgnoreCase(searchId)) {
                foundItem = item;
                break;
            }
        }

        if (foundItem != null) {
            displayArea.append("[Search Result] Found -> ID: " + foundItem.id 
                + " | Name: " + foundItem.name 
                + " | Calories: " + foundItem.calories + " kcal" 
                + " | Info: " + foundItem.info + "\n");
        } else {
            JOptionPane.showMessageDialog(this, "Meal ID '" + searchId + "' not found!", "Search Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
