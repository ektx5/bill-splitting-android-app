package com.example.billsplitz_mad_project;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import android.content.Intent;
import android.database.Cursor;
import android.graphics.*;
import android.graphics.pdf.PdfDocument;
import android.os.Bundle;
import android.widget.*;
import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

public class SummaryActivity extends AppCompatActivity {

    ListView listSummary;
    Button btnBack, btnGeneratePDF;
    DBHelper dbHelper;
    List<String> summaryList;
    TextView tvTotalAmount, tvTripTitle; // Trip title text view
    String tripName = ""; // Trip name variable

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_summary);

        // Initialize UI elements
        listSummary = findViewById(R.id.listSummary);
        tvTotalAmount = findViewById(R.id.tvTotalAmount);
        tvTripTitle = findViewById(R.id.tvTripTitle); // ✅ initialize trip title view
        btnBack = findViewById(R.id.btnBack);
        btnGeneratePDF = findViewById(R.id.btnGeneratePDF);
        dbHelper = new DBHelper(this);
        summaryList = new ArrayList<>();

        // ✅ Get trip name from Intent
        tripName = getIntent().getStringExtra("tripName");
        if (tripName == null || tripName.isEmpty()) {
            tripName = "Unnamed Trip";
        }

        // Show trip name at the top
        tvTripTitle.setText("Trip: " + tripName);

        loadSummaryData();

        // Back button → go to main activity
        btnBack.setOnClickListener(v -> {
            Intent intent = new Intent(SummaryActivity.this, MainActivity.class);
            startActivity(intent);
            finish();
        });

        // Generate PDF button
        btnGeneratePDF.setOnClickListener(v -> generatePdfReport());
    }

    private void loadSummaryData() {
        Cursor cursor = dbHelper.getAllExpenses();
        double total = 0;
        summaryList.clear();

        if (cursor != null && cursor.moveToFirst()) {
            do {
                String name = cursor.getString(cursor.getColumnIndexOrThrow("name"));
                double amount = cursor.getDouble(cursor.getColumnIndexOrThrow("amount"));
                String category = cursor.getString(cursor.getColumnIndexOrThrow("category"));
                String date = cursor.getString(cursor.getColumnIndexOrThrow("date"));
                String time = cursor.getString(cursor.getColumnIndexOrThrow("time"));

                total += amount;

                summaryList.add("🧍 Name: " + name +
                        "\n💰 Amount: ₹" + amount +
                        "\n📂 Category: " + category +
                        "\n📅 Date: " + date +
                        "\n⏰ Time: " + time);
            } while (cursor.moveToNext());
            cursor.close();
        }

        // Calculate total and split per head
        List<String> members = dbHelper.getAllMembers();
        int memberCount = members.size();
        tvTotalAmount.setText("Trip: " + tripName + "\n\nTotal Expense: ₹" + total);

        if (memberCount > 0) {
            double perHead = total / memberCount;
            tvTotalAmount.append("\nNo. of Members: " + memberCount +
                    "\nEach Should Pay: ₹" + String.format("%.2f", perHead));
        } else {
            tvTotalAmount.append("\nNo members found to split the bill.");
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1, summaryList);
        listSummary.setAdapter(adapter);
    }

    private void generatePdfReport() {
        try {
            if (summaryList.isEmpty()) {
                Toast.makeText(this, "No data to generate PDF!", Toast.LENGTH_SHORT).show();
                return;
            }

            PdfDocument pdfDocument = new PdfDocument();
            Paint paint = new Paint();
            Paint titlePaint = new Paint();

            PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(595, 842, 1).create();
            PdfDocument.Page page = pdfDocument.startPage(pageInfo);
            Canvas canvas = page.getCanvas();

            // ✅ Add trip name and title
            titlePaint.setTextAlign(Paint.Align.CENTER);
            titlePaint.setTypeface(Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD));
            titlePaint.setTextSize(20);
            canvas.drawText("Trip: " + tripName, 297, 40, titlePaint);
            canvas.drawText("BillSplitz - Expense Summary", 297, 70, titlePaint);

            paint.setTextSize(14);
            paint.setColor(Color.BLACK);

            int y = 100;
            double total = 0;

            // Draw expense list
            for (String line : summaryList) {
                for (String textLine : line.split("\n")) {
                    canvas.drawText(textLine, 40, y, paint);
                    y += 25;
                }
                y += 15;

                // Extract amount for total calculation
                if (line.contains("₹")) {
                    try {
                        String amt = line.split("₹")[1].split("\n")[0];
                        total += Double.parseDouble(amt);
                    } catch (Exception ignored) {}
                }
            }

            // ✅ Add total and split details at the bottom
            y += 20;
            List<String> members = dbHelper.getAllMembers();
            int memberCount = members.size();
            canvas.drawText("Total Expense: ₹" + total, 40, y, paint);
            y += 25;

            if (memberCount > 0) {
                double perHead = total / memberCount;
                canvas.drawText("No. of Members: " + memberCount, 40, y, paint);
                y += 25;
                canvas.drawText("Each Should Pay: ₹" + String.format("%.2f", perHead), 40, y, paint);
            } else {
                canvas.drawText("No members found to split the bill.", 40, y, paint);
            }

            pdfDocument.finishPage(page);

            File file = new File(getExternalFilesDir(null), "BillSplitz_Summary.pdf");
            pdfDocument.writeTo(new FileOutputStream(file));
            pdfDocument.close();

            Toast.makeText(this, "PDF generated successfully!", Toast.LENGTH_SHORT).show();
            sharePdf(file);

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Error generating PDF: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void sharePdf(File file) {
        try {
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("application/pdf");
            intent.putExtra(Intent.EXTRA_STREAM,
                    FileProvider.getUriForFile(this,
                            "com.example.billsplitz_mad_project.fileprovider", file));
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(intent, "Share PDF using"));
        } catch (Exception e) {
            Toast.makeText(this, "Error sharing PDF: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}
