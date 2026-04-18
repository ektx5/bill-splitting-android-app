package com.example.billsplitz_mad_project;

import androidx.appcompat.app.AppCompatActivity;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.widget.*;
import java.util.*;
import android.database.Cursor;

public class MainActivity extends AppCompatActivity {

    TextView tvExpensesList;
    EditText etMemberName, etAmountPaid, etTripName;
    Spinner spinnerMembers2, spinnerMember1; // category + member spinners
    Button btnAddExpense, btnPickDate, btnPickTime, btnViewSummary;

    DBHelper dbHelper;
    Calendar calendar;
    String selectedDate = "", selectedTime = "", selectedCategory = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // 🔹 Initialize all UI components
        etMemberName = findViewById(R.id.etMemberName);
        etAmountPaid = findViewById(R.id.etAmountPaid);
        etTripName = findViewById(R.id.etTripName); // ✅ trip name input
        spinnerMembers2 = findViewById(R.id.spinnerMembers2); // category
        spinnerMember1 = findViewById(R.id.spinnerMember1); // member
        tvExpensesList = findViewById(R.id.tvExpensesList);
        btnAddExpense = findViewById(R.id.btnAddExpense);
        btnPickDate = findViewById(R.id.btnPickDate);
        btnPickTime = findViewById(R.id.btnPickTime);
        btnViewSummary = findViewById(R.id.btnViewSummary);

        dbHelper = new DBHelper(this);
        calendar = Calendar.getInstance();

        // ✅ View Summary Button WITH trip name passed
        btnViewSummary.setOnClickListener(v -> {
            String tripName = etTripName.getText().toString().trim();
            if (tripName.isEmpty()) {
                tripName = "Unnamed Trip"; // default if user leaves blank
            }
            Intent intent = new Intent(MainActivity.this, SummaryActivity.class);
            intent.putExtra("tripName", tripName);
            startActivity(intent);
        });

        // 🔹 Load existing members into spinner
        loadSpinnerData();

        // 🔹 Load categories into category spinner
        ArrayAdapter<CharSequence> categoryAdapter = ArrayAdapter.createFromResource(
                this, R.array.category_array, android.R.layout.simple_spinner_item);
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerMembers2.setAdapter(categoryAdapter);

        spinnerMembers2.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> adapterView, android.view.View view, int i, long l) {
                selectedCategory = adapterView.getItemAtPosition(i).toString();
            }
            @Override
            public void onNothingSelected(AdapterView<?> adapterView) {}
        });

        // 🔹 Date Picker
        btnPickDate.setOnClickListener(v -> {
            int year = calendar.get(Calendar.YEAR);
            int month = calendar.get(Calendar.MONTH);
            int day = calendar.get(Calendar.DAY_OF_MONTH);

            new DatePickerDialog(MainActivity.this, (view, y, m, d) -> {
                selectedDate = d + "/" + (m + 1) + "/" + y;
                Toast.makeText(MainActivity.this, "Date selected: " + selectedDate, Toast.LENGTH_SHORT).show();
            }, year, month, day).show();
        });

        // 🔹 Time Picker
        btnPickTime.setOnClickListener(v -> {
            int hour = calendar.get(Calendar.HOUR_OF_DAY);
            int minute = calendar.get(Calendar.MINUTE);

            new TimePickerDialog(MainActivity.this, (view, h, m) -> {
                selectedTime = h + ":" + String.format("%02d", m);
                Toast.makeText(MainActivity.this, "Time selected: " + selectedTime, Toast.LENGTH_SHORT).show();
            }, hour, minute, true).show();
        });

        // 🔹 When user selects member from spinner → show expenses
        spinnerMember1.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, android.view.View view, int position, long id) {
                String selectedMember = parent.getItemAtPosition(position).toString();
                if (!selectedMember.equals("Select Member")) {
                    displayMemberExpenses(selectedMember);
                } else {
                    tvExpensesList.setText("Select a member to view expenses");
                }
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        // 🔹 Add Expense Button
        btnAddExpense.setOnClickListener(v -> validateAndAddExpense());
    }

    // ✅ Validate before adding expense
    private void validateAndAddExpense() {
        String name = etMemberName.getText().toString().trim();
        String amtStr = etAmountPaid.getText().toString().trim();

        if (name.isEmpty()) {
            Toast.makeText(this, "⚠️ Enter member name!", Toast.LENGTH_SHORT).show();
            return;
        }

        if (amtStr.isEmpty()) {
            Toast.makeText(this, "⚠️ Enter amount paid!", Toast.LENGTH_SHORT).show();
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amtStr);
            if (amount <= 0) {
                Toast.makeText(this, "⚠️ Amount must be greater than zero!", Toast.LENGTH_SHORT).show();
                return;
            }
        } catch (NumberFormatException e) {
            Toast.makeText(this, "⚠️ Invalid amount entered!", Toast.LENGTH_SHORT).show();
            return;
        }

        if (selectedCategory.isEmpty() || selectedCategory.equals("Select Category")) {
            Toast.makeText(this, "⚠️ Please select a category!", Toast.LENGTH_SHORT).show();
            return;
        }

        if (selectedDate.isEmpty()) {
            Toast.makeText(this, "⚠️ Please select a date!", Toast.LENGTH_SHORT).show();
            return;
        }

        if (selectedTime.isEmpty()) {
            Toast.makeText(this, "⚠️ Please select a time!", Toast.LENGTH_SHORT).show();
            return;
        }

        // ✅ All checks passed → Add expense
        dbHelper.addExpense(name, amount, selectedCategory, selectedDate, selectedTime);
        Toast.makeText(this, "✅ Expense added under " + selectedCategory + "!", Toast.LENGTH_SHORT).show();

        etMemberName.setText("");
        etAmountPaid.setText("");
        selectedDate = "";
        selectedTime = "";
        spinnerMembers2.setSelection(0);
        loadSpinnerData();
    }

    private void loadSpinnerData() {
        List<String> members = dbHelper.getAllMembers();
        if (members.isEmpty()) members.add("Select Member");

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, members);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerMember1.setAdapter(adapter);
    }

    private void displayMemberExpenses(String memberName) {
        Cursor cursor = dbHelper.getExpensesByMember(memberName);
        StringBuilder expensesText = new StringBuilder();
        double total = 0;

        if (cursor != null && cursor.moveToFirst()) {
            do {
                double amount = cursor.getDouble(cursor.getColumnIndexOrThrow("amount"));
                String category = cursor.getString(cursor.getColumnIndexOrThrow("category"));
                String date = cursor.getString(cursor.getColumnIndexOrThrow("date"));
                String time = cursor.getString(cursor.getColumnIndexOrThrow("time"));

                total += amount;

                expensesText.append("💰 ₹").append(amount)
                        .append(" | ").append(category)
                        .append("\n📅 ").append(date)
                        .append("  ⏰ ").append(time)
                        .append("\n\n");
            } while (cursor.moveToNext());
            cursor.close();
        } else {
            expensesText.append("No expenses found for ").append(memberName);
        }

        expensesText.append("\nTotal for ").append(memberName).append(": ₹").append(total);
        tvExpensesList.setText(expensesText.toString());
    }
}
