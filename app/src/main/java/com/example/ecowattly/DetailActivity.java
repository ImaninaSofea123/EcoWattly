package com.example.ecowattly;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.database.Cursor;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class DetailActivity extends AppCompatActivity {

    Button btnDetailMonth;

    EditText etUnit;

    TextView tvRebate;
    TextView tvBlock1, tvBlock2, tvBlock3, tvBlock4;
    TextView tvTotal, tvSavings, tvFinal;

    DatabaseHelper db;

    long billId;

    Calendar selectedMonth = Calendar.getInstance();

    SimpleDateFormat monthFormat =
            new SimpleDateFormat("MMMM yyyy", Locale.ENGLISH);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detail);

        db = new DatabaseHelper(this);

        billId = getIntent().getLongExtra("bill_id", -1);

        if (billId == -1) {
            finish();
            return;
        }

        // Connect XML views
        btnDetailMonth = findViewById(R.id.btnDetailMonth);
        etUnit = findViewById(R.id.etDetailUnit);

        tvRebate = findViewById(R.id.tvDetailRebate);

        tvBlock1 = findViewById(R.id.tvBlock1);
        tvBlock2 = findViewById(R.id.tvBlock2);
        tvBlock3 = findViewById(R.id.tvBlock3);
        tvBlock4 = findViewById(R.id.tvBlock4);

        tvTotal = findViewById(R.id.tvDetailTotal);
        tvSavings = findViewById(R.id.tvDetailSavings);
        tvFinal = findViewById(R.id.tvDetailFinal);

        // Select billing month
        btnDetailMonth.setOnClickListener(v -> showMonthPicker());

        // Load existing bill
        loadBill();

        // Save changes
        findViewById(R.id.btnUpdate)
                .setOnClickListener(v -> updateBill());

        // Delete record
        findViewById(R.id.btnDelete)
                .setOnClickListener(v -> confirmDelete());

        // Back to History
        findViewById(R.id.btnBackHistory)
                .setOnClickListener(v -> finish());

        // Refresh preview when user finishes editing usage
        etUnit.setOnFocusChangeListener((view, hasFocus) -> {
            if (!hasFocus) {
                refreshPreview();
            }
        });
    }

    // Update month button
    private void updateMonthButton() {

        btnDetailMonth.setText(
                monthFormat.format(selectedMonth.getTime()) + "  ▼");
    }

    // Month picker
    private void showMonthPicker() {

        DatePickerDialog dialog = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {

                    selectedMonth.set(Calendar.YEAR, year);
                    selectedMonth.set(Calendar.MONTH, month);
                    selectedMonth.set(Calendar.DAY_OF_MONTH, 1);

                    updateMonthButton();
                    refreshPreview();
                },
                selectedMonth.get(Calendar.YEAR),
                selectedMonth.get(Calendar.MONTH),
                1
        );

        dialog.show();
    }

    // Load saved bill from database
    private void loadBill() {

        try (Cursor cursor = db.getBillById(billId)) {

            if (cursor == null || !cursor.moveToFirst()) {

                Toast.makeText(this,
                        "Record not found",
                        Toast.LENGTH_SHORT).show();

                finish();
                return;
            }

            String month = cursor.getString(
                    cursor.getColumnIndexOrThrow("month"));

            int unit = cursor.getInt(
                    cursor.getColumnIndexOrThrow("unit"));

            try {

                selectedMonth.setTime(monthFormat.parse(month));

            } catch (ParseException | NullPointerException e) {

                selectedMonth = Calendar.getInstance();
            }

            updateMonthButton();

            etUnit.setText(String.valueOf(unit));

            // Recalculate rebate automatically from usage
            refreshPreview();
        }
    }

    // Calculate and display bill preview
    private void refreshPreview() {

        String input = etUnit.getText().toString().trim();

        if (input.isEmpty()) {
            return;
        }

        try {

            int unit = Integer.parseInt(input);

            if (unit < 1 || unit > 1000) {
                return;
            }

            // Calculate tariff blocks
            double[] charges = BillCalculator.calculateBlocks(unit);

            double total = BillCalculator.calculateTotal(unit);

            // Automatically determine rebate percentage
            double rebateRate =
                    BillCalculator.calculateRebateRate(unit);

            // Calculate rebate amount
            double rebateAmount =
                    BillCalculator.calculateRebateAmount(total, rebateRate);

            // Calculate final cost
            double finalCost = total - rebateAmount;

            showAmounts(
                    unit,
                    charges,
                    total,
                    rebateRate,
                    rebateAmount,
                    finalCost
            );

        } catch (NumberFormatException e) {
            // Wait for valid input
        }
    }

    // Display all calculation results
    private void showAmounts(
            int unit,
            double[] charges,
            double total,
            double rebateRate,
            double rebateAmount,
            double finalCost) {

        tvBlock1.setText(String.format(Locale.US,
                "First 200 kWh: RM %.2f", charges[0]));

        tvBlock2.setText(String.format(Locale.US,
                "Next 100 kWh: RM %.2f", charges[1]));

        tvBlock3.setText(String.format(Locale.US,
                "Next 300 kWh: RM %.2f", charges[2]));

        tvBlock4.setText(String.format(Locale.US,
                "Next 400 kWh: RM %.2f", charges[3]));

        tvRebate.setText(String.format(Locale.US,
                "%.0f%%", rebateRate));

        tvTotal.setText(String.format(Locale.US,
                "Total Gross Charges: RM %.2f", total));

        tvSavings.setText(String.format(Locale.US,
                "Rebate Deduction (%.0f%%): RM %.2f",
                rebateRate, rebateAmount));

        tvFinal.setText(String.format(Locale.US,
                "%.2f", finalCost));
    }

    // Validate and update bill
    private void updateBill() {

        String input = etUnit.getText().toString().trim();

        if (input.isEmpty()) {

            etUnit.setError("Please enter electricity usage");
            etUnit.requestFocus();
            return;
        }

        int unit;

        try {

            unit = Integer.parseInt(input);

        } catch (NumberFormatException e) {

            etUnit.setError("Enter a valid whole number");
            etUnit.requestFocus();
            return;
        }

        if (unit < 1 || unit > 1000) {

            etUnit.setError("Usage must be between 1 and 1000 kWh");
            etUnit.requestFocus();
            return;
        }

        String month = monthFormat.format(selectedMonth.getTime());

        double total = BillCalculator.calculateTotal(unit);

        // Automatic rebate based on updated usage
        double rebateRate =
                BillCalculator.calculateRebateRate(unit);

        double rebateAmount =
                BillCalculator.calculateRebateAmount(total, rebateRate);

        double finalCost = total - rebateAmount;

        // Save the rebate percentage in the existing database column
        db.updateBill(
                billId,
                month,
                unit,
                total,
                rebateRate,
                finalCost
        );

        Toast.makeText(this,
                "Bill details updated successfully!",
                Toast.LENGTH_SHORT).show();

        // Refresh displayed values
        refreshPreview();
    }

    // Confirmation before deleting record
    private void confirmDelete() {

        new AlertDialog.Builder(this)
                .setTitle("Delete Bill Record")
                .setMessage("Are you sure you want to delete this bill record?")
                .setPositiveButton("Delete", (dialog, which) -> {

                    db.deleteBill(billId);

                    Toast.makeText(this,
                            "Bill record deleted",
                            Toast.LENGTH_SHORT).show();

                    finish();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}

