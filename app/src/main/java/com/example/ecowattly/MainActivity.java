package com.example.ecowattly;

import android.app.DatePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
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

    // layoutResult = calculation summary card
    // layoutTariff = tariff rate tiles (hidden while the result is shown)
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

        seekRebate = findViewById(R.id.seekRebate);

        tvRebate = findViewById(R.id.tvRebate);
        tvTotalCharges = findViewById(R.id.tvTotalCharges);
        tvFinalCost = findViewById(R.id.tvFinalCost);
        tvSavings = findViewById(R.id.tvSavings);
        tvSaveStatus = findViewById(R.id.tvSaveStatus);

        tvSummaryMonth = findViewById(R.id.tvSummaryMonth);
        tvSummaryUnit = findViewById(R.id.tvSummaryUnit);
        tvSummaryRebate = findViewById(R.id.tvSummaryRebate);

        layoutResult = findViewById(R.id.layoutResult);
        layoutTariff = findViewById(R.id.layoutTariff);

        // Automatically display the current month.
        updateMonthButton();

        // Default rebate = 0.5%.
        // Each progress step represents 0.5%.
        seekRebate.setMax(10);
        seekRebate.setProgress(1);
        updateRebateLabel(1);

        seekRebate.setOnSeekBarChangeListener(
                new SeekBar.OnSeekBarChangeListener() {

                    @Override
                    public void onProgressChanged(
                            SeekBar seekBar,
                            int progress,
                            boolean fromUser) {

                        updateRebateLabel(progress);
                    }

                    @Override
                    public void onStartTrackingTouch(SeekBar seekBar) {
                    }

                    @Override
                    public void onStopTrackingTouch(SeekBar seekBar) {
                    }
                }
        );

        // Open month and year picker.
        btnSelectMonth.setOnClickListener(v -> showMonthPicker());

        btnCalculate.setOnClickListener(v -> calculateAndSave());

        // Pressing "Done" on the keyboard also calculates.
        etUnit.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                calculateAndSave();
                return true;
            }
            return false;
        });

        btnViewHistory.setOnClickListener(v ->
                openPage(HistoryActivity.class));

        findViewById(R.id.navHome).setOnClickListener(v -> {
            // Already on calculator page.
        });

        findViewById(R.id.navHistory).setOnClickListener(v ->
                openPage(HistoryActivity.class));

        findViewById(R.id.navAbout).setOnClickListener(v ->
                openPage(AboutActivity.class));
    }

    private void updateMonthButton() {

        String month = monthFormat.format(
                selectedMonth.getTime());

        btnSelectMonth.setText(month + "  ▼");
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

    private void updateRebateLabel(int progress) {

        double rebate = progress * 0.5;

        tvRebate.setText(
                String.format(Locale.US, "%.1f%%", rebate));
    }

    // Shows the result card and hides the tariff tiles.
    private void showResult() {
        layoutResult.setVisibility(View.VISIBLE);
        layoutTariff.setVisibility(View.GONE);
    }

    // Hides the result card and brings the tariff tiles back.
    private void hideResult() {
        layoutResult.setVisibility(View.GONE);
        layoutTariff.setVisibility(View.VISIBLE);
    }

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

        String month = monthFormat.format(
                selectedMonth.getTime());

        double rebate = seekRebate.getProgress() * 0.5;

        double total = BillCalculator.calculateTotal(unit);

        double finalCost =
                BillCalculator.calculateFinal(total, rebate);

        double savings = total - finalCost;

        long id = db.insertBill(
                month, unit, total, rebate, finalCost);

        if (id == -1) {

            Toast.makeText(this,
                    "Unable to save estimate. Please try again.",
                    Toast.LENGTH_LONG).show();

            hideResult();
            return;
        }

        // Display calculation summary on the same page.

        tvSummaryMonth.setText("Billing Month: " + month);

        tvSummaryUnit.setText("Total Units: " + unit + " kWh");

        tvSummaryRebate.setText(
                String.format(Locale.US,
                        "Applied Rebate: %.1f%%", rebate));

        tvTotalCharges.setText(
                String.format(Locale.US,
                        "Total Gross Charges: RM %.2f", total));

        tvSavings.setText(
                String.format(Locale.US,
                        "Rebate Deduction: RM %.2f", savings));

        tvFinalCost.setText(
                String.format(Locale.US,
                        "RM %.2f", finalCost));
        hideKeyboard();
        showResult();

        Toast.makeText(this,
                "Estimate saved successfully!",
                Toast.LENGTH_SHORT).show();
    }

    private void openPage(Class<?> destination) {

        startActivity(new Intent(this, destination));
    }
}
