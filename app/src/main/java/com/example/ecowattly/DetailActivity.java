package com.example.ecowattly;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.database.Cursor;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.SeekBar;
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
    SeekBar seekRebate;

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

        btnDetailMonth = findViewById(R.id.btnDetailMonth);
        etUnit = findViewById(R.id.etDetailUnit);
        seekRebate = findViewById(R.id.seekDetailRebate);

        tvRebate = findViewById(R.id.tvDetailRebate);

        tvBlock1 = findViewById(R.id.tvBlock1);
        tvBlock2 = findViewById(R.id.tvBlock2);
        tvBlock3 = findViewById(R.id.tvBlock3);
        tvBlock4 = findViewById(R.id.tvBlock4);

        tvTotal = findViewById(R.id.tvDetailTotal);
        tvSavings = findViewById(R.id.tvDetailSavings);
        tvFinal = findViewById(R.id.tvDetailFinal);

        seekRebate.setMax(10);

        seekRebate.setOnSeekBarChangeListener(
                new SeekBar.OnSeekBarChangeListener() {

                    @Override
                    public void onProgressChanged(
                            SeekBar bar, int progress, boolean fromUser) {

                        double rebate = progress * 0.5;

                        tvRebate.setText(
                                String.format(Locale.US,
                                        "%.1f%%", rebate));

                        if (fromUser) {
                            refreshPreview();
                        }
                    }

                    @Override
                    public void onStartTrackingTouch(SeekBar bar) {
                    }

                    @Override
                    public void onStopTrackingTouch(SeekBar bar) {
                    }
                }
        );

        btnDetailMonth.setOnClickListener(v -> showMonthPicker());

        loadBill();

        findViewById(R.id.btnUpdate)
                .setOnClickListener(v -> updateBill());

        findViewById(R.id.btnDelete)
                .setOnClickListener(v -> confirmDelete());

        findViewById(R.id.btnBackHistory)
                .setOnClickListener(v -> finish());

        etUnit.setOnFocusChangeListener((view, hasFocus) -> {
            if (!hasFocus) {
                refreshPreview();
            }
        });
    }

    private void updateMonthButton() {

        btnDetailMonth.setText(
                monthFormat.format(selectedMonth.getTime()) + "  ▼");
    }

    private void showMonthPicker() {

        DatePickerDialog dialog = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {

                    selectedMonth.set(Calendar.YEAR, year);
                    selectedMonth.set(Calendar.MONTH, month);
                    selectedMonth.set(Calendar.DAY_OF_MONTH, 1);

                    updateMonthButton();
                },
                selectedMonth.get(Calendar.YEAR),
                selectedMonth.get(Calendar.MONTH),
                1
        );

        dialog.show();
    }

    private void loadBill() {

        try (Cursor cursor = db.getBillById(billId)) {

            if (!cursor.moveToFirst()) {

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

            double rebate = cursor.getDouble(
                    cursor.getColumnIndexOrThrow("rebate"));

            try {
                selectedMonth.setTime(monthFormat.parse(month));
            } catch (ParseException e) {
                selectedMonth = Calendar.getInstance();
            }

            updateMonthButton();

            etUnit.setText(String.valueOf(unit));

            int progress = (int) Math.round(rebate * 2);

            seekRebate.setProgress(progress);

            tvRebate.setText(
                    String.format(Locale.US, "%.1f%%", rebate));

            refreshPreview();
        }
    }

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

            double rebate = seekRebate.getProgress() * 0.5;

            double total = BillCalculator.calculateTotal(unit);

            double finalCost =
                    BillCalculator.calculateFinal(total, rebate);

            showAmounts(unit, total, rebate, finalCost);

        } catch (NumberFormatException e) {
            // Wait for valid input.
        }
    }

    private void showAmounts(
            int unit,
            double total,
            double rebate,
            double finalCost) {

        double[] charges = BillCalculator.calculateBlocks(unit);

        int remaining = unit;

        int block1 = Math.min(remaining, 200);
        remaining -= block1;

        int block2 = Math.min(remaining, 100);
        remaining -= block2;

        int block3 = Math.min(remaining, 300);
        remaining -= block3;

        int block4 = remaining;

        tvBlock1.setText(String.format(Locale.US,
                "First %d kWh × RM0.218 = RM %.2f",
                block1, charges[0]));

        tvBlock2.setText(String.format(Locale.US,
                "Next %d kWh × RM0.334 = RM %.2f",
                block2, charges[1]));

        tvBlock3.setText(String.format(Locale.US,
                "Next %d kWh × RM0.516 = RM %.2f",
                block3, charges[2]));

        tvBlock4.setText(String.format(Locale.US,
                "Next %d kWh × RM0.546 = RM %.2f",
                block4, charges[3]));

        double savings = total - finalCost;

        tvTotal.setText(String.format(Locale.US,
                "Total Gross Charges: RM %.2f", total));

        tvSavings.setText(String.format(Locale.US,
                "Rebate Deduction (%.1f%%): RM %.2f",
                rebate, savings));

        tvFinal.setText(String.format(Locale.US,
                " %.2f", finalCost));
    }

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

            etUnit.setError("Usage must be 1 to 1000 kWh");
            etUnit.requestFocus();
            return;
        }

        String month = monthFormat.format(
                selectedMonth.getTime());

        double rebate = seekRebate.getProgress() * 0.5;

        double total = BillCalculator.calculateTotal(unit);

        double finalCost =
                BillCalculator.calculateFinal(total, rebate);

        int rows = db.updateBill(
                billId, month, unit, total, rebate, finalCost);

        if (rows > 0) {

            showAmounts(unit, total, rebate, finalCost);

            Toast.makeText(this,
                    "Record updated successfully",
                    Toast.LENGTH_SHORT).show();

        } else {

            Toast.makeText(this,
                    "Unable to update record",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void confirmDelete() {

        new AlertDialog.Builder(this)
                .setTitle("Delete Record?")
                .setMessage(
                        "Are you sure you want to delete this bill? " +
                                "This action cannot be undone.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> {

                    int rows = db.deleteBill(billId);

                    if (rows > 0) {

                        Toast.makeText(this,
                                "Record deleted",
                                Toast.LENGTH_SHORT).show();

                        finish();

                    } else {

                        Toast.makeText(this,
                                "Unable to delete record",
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }
}

