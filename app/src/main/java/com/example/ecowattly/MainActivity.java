package com.example.ecowattly;

import android.app.DatePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    EditText etUnit;

    Button btnSelectMonth, btnCalculate, btnViewHistory;

    SeekBar seekRebate;

    TextView tvRebate, tvTotalCharges;
    TextView tvFinalCost, tvSavings, tvSaveStatus;
    TextView tvSummaryMonth, tvSummaryUnit, tvSummaryRebate;

    LinearLayout layoutResult, layoutTariff;

    DatabaseHelper db;

    Calendar selectedMonth = Calendar.getInstance();

    SimpleDateFormat monthFormat =
            new SimpleDateFormat("MMMM yyyy", Locale.ENGLISH);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        db = new DatabaseHelper(this);

        etUnit = findViewById(R.id.etUnit);

        btnSelectMonth = findViewById(R.id.btnSelectMonth);
        btnCalculate = findViewById(R.id.btnCalculate);
        btnViewHistory = findViewById(R.id.btnViewHistory);

        // Display automatic rebate information
        tvRebate = findViewById(R.id.tvRebate);

        // Calculation result views
        tvTotalCharges = findViewById(R.id.tvTotalCharges);
        tvFinalCost = findViewById(R.id.tvFinalCost);
        tvSavings = findViewById(R.id.tvSavings);
        tvSaveStatus = findViewById(R.id.tvSaveStatus);

        tvSummaryMonth = findViewById(R.id.tvSummaryMonth);
        tvSummaryUnit = findViewById(R.id.tvSummaryUnit);
        tvSummaryRebate = findViewById(R.id.tvSummaryRebate);

        layoutResult = findViewById(R.id.layoutResult);
        layoutTariff = findViewById(R.id.layoutTariff);

        updateMonthButton();

        // Month selection
        btnSelectMonth.setOnClickListener(v -> showMonthPicker());

        // Automatically update calculation preview when usage changes
        etUnit.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count) {

                updatePreview();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        // Calculate and save
        btnCalculate.setOnClickListener(v -> calculateAndSave());

        // Keyboard Done button
        etUnit.setOnEditorActionListener((v, actionId, event) -> {

            if (actionId == EditorInfo.IME_ACTION_DONE) {
                calculateAndSave();
                return true;
            }

            return false;
        });

        // History button
        btnViewHistory.setOnClickListener(v ->
                openPage(HistoryActivity.class));

        // Bottom navigation
        findViewById(R.id.navHome).setOnClickListener(v -> {
            // Already on Home page
        });

        findViewById(R.id.navHistory).setOnClickListener(v ->
                openPage(HistoryActivity.class));

        findViewById(R.id.navAbout).setOnClickListener(v ->
                openPage(AboutActivity.class));
    }

    // Update month button
    private void updateMonthButton() {

        String month = monthFormat.format(selectedMonth.getTime());

        btnSelectMonth.setText(month + "  ▼");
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

                    updatePreview();
                },
                selectedMonth.get(Calendar.YEAR),
                selectedMonth.get(Calendar.MONTH),
                1
        );

        dialog.show();
    }

    // Show calculation result
    private void showResult() {

        layoutResult.setVisibility(View.VISIBLE);
        layoutTariff.setVisibility(View.GONE);
    }

    // Hide calculation result
    private void hideResult() {

        layoutResult.setVisibility(View.GONE);
        layoutTariff.setVisibility(View.VISIBLE);
    }

    // Hide keyboard
    private void hideKeyboard() {

        View view = getCurrentFocus();

        if (view != null) {

            InputMethodManager imm = (InputMethodManager)
                    getSystemService(Context.INPUT_METHOD_SERVICE);

            if (imm != null) {
                imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
            }
        }
    }

    // Live preview without saving to database
    private void updatePreview() {

        String input = etUnit.getText().toString().trim();

        if (input.isEmpty()) {
            hideResult();
            return;
        }

        try {

            int unit = Integer.parseInt(input);

            if (unit < 1 || unit > 1000) {
                hideResult();
                return;
            }

            displayCalculation(unit, false);

        } catch (NumberFormatException e) {

            hideResult();
        }
    }

    // Display automatic calculation
    private void displayCalculation(int unit, boolean saved) {

        String month = monthFormat.format(selectedMonth.getTime());

        // Calculate total charges
        double total = BillCalculator.calculateTotal(unit);

        // Automatically determine rebate percentage
        double rebateRate =
                BillCalculator.calculateRebateRate(unit);

        // Calculate rebate amount
        double rebateAmount =
                BillCalculator.calculateRebateAmount(total, rebateRate);

        // Calculate final bill
        double finalCost =
                BillCalculator.calculateFinal(total, rebateAmount);

        tvSummaryMonth.setText("Billing Month: " + month);

        tvSummaryUnit.setText("Total Units: " + unit + " kWh");

        tvSummaryRebate.setText(
                String.format(Locale.US,
                        "Automatic Rebate: %.0f%%", rebateRate));

        tvTotalCharges.setText(
                String.format(Locale.US,
                        "Total Gross Charges: RM %.2f", total));

        tvSavings.setText(
                String.format(Locale.US,
                        "Rebate Amount: RM %.2f", rebateAmount));

        tvFinalCost.setText(
                String.format(Locale.US,
                        "RM %.2f", finalCost));

        if (saved) {

            tvSaveStatus.setText("Estimate saved successfully!");

        } else {

            tvSaveStatus.setText(
                    "Live calculation preview - tap Calculate to save.");
        }

        showResult();
    }

    // Validate input and save calculation
    private void calculateAndSave() {

        String input = etUnit.getText().toString().trim();

        if (input.isEmpty()) {

            etUnit.setError("Please enter electricity usage");
            etUnit.requestFocus();
            hideResult();
            return;
        }

        int unit;

        try {

            unit = Integer.parseInt(input);

        } catch (NumberFormatException e) {

            etUnit.setError("Enter a valid whole number");
            etUnit.requestFocus();
            hideResult();
            return;
        }

        if (unit < 1 || unit > 1000) {

            etUnit.setError("Usage must be 1 to 1000 kWh");
            etUnit.requestFocus();
            hideResult();
            return;
        }

        String month = monthFormat.format(selectedMonth.getTime());

        // Calculate bill automatically
        double total = BillCalculator.calculateTotal(unit);

        double rebateRate =
                BillCalculator.calculateRebateRate(unit);

        double rebateAmount =
                BillCalculator.calculateRebateAmount(total, rebateRate);

        double finalCost =
                BillCalculator.calculateFinal(total, rebateAmount);

        // Save rebate percentage in the existing rebate database column
        long id = db.insertBill(
                month, unit, total, rebateRate, finalCost);

        if (id == -1) {

            Toast.makeText(this,
                    "Unable to save estimate. Please try again.",
                    Toast.LENGTH_LONG).show();

            return;
        }

        hideKeyboard();

        displayCalculation(unit, true);

        Toast.makeText(this,
                "Estimate saved successfully!",
                Toast.LENGTH_SHORT).show();
    }

    // Open another activity
    private void openPage(Class<?> destination) {

        startActivity(new Intent(this, destination));
    }
}

