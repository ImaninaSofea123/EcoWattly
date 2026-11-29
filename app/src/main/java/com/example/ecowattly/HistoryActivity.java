package com.example.ecowattly;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.Locale;

public class HistoryActivity extends AppCompatActivity {

    ListView listViewBills;
    TextView tvEmptyHistory, tvRecordCount;
    LinearLayout layoutEmptyHistory;
    Button btnStartCalculating;

    DatabaseHelper db;

    ArrayList<String> months = new ArrayList<>();
    ArrayList<Double> costs = new ArrayList<>();
    ArrayList<Long> ids = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        db = new DatabaseHelper(this);

        listViewBills = findViewById(R.id.listViewBills);
        tvEmptyHistory = findViewById(R.id.tvEmptyHistory);
        tvRecordCount = findViewById(R.id.tvRecordCount);
        layoutEmptyHistory = findViewById(R.id.layoutEmptyHistory);
        btnStartCalculating = findViewById(R.id.btnStartCalculating);

        findViewById(R.id.navHome).setOnClickListener(
                v -> openPage(MainActivity.class));

        findViewById(R.id.navHistory).setOnClickListener(
                v -> { });

        findViewById(R.id.navAbout).setOnClickListener(
                v -> openPage(AboutActivity.class));

        btnStartCalculating.setOnClickListener(
                v -> openPage(MainActivity.class));

        listViewBills.setOnItemClickListener(
                (parent, view, position, id) -> {

                    Intent intent = new Intent(
                            HistoryActivity.this,
                            DetailActivity.class);

                    intent.putExtra("bill_id", ids.get(position));
                    startActivity(intent);
                });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadBills();
    }

    private void loadBills() {

        months.clear();
        costs.clear();
        ids.clear();

        try (Cursor cursor = db.getAllBills()) {

            while (cursor.moveToNext()) {

                ids.add(cursor.getLong(
                        cursor.getColumnIndexOrThrow("id")));

                months.add(cursor.getString(
                        cursor.getColumnIndexOrThrow("month")));

                costs.add(cursor.getDouble(
                        cursor.getColumnIndexOrThrow("final_cost")));
            }
        }

        int count = months.size();

        tvRecordCount.setText(
                count + (count == 1 ? " Record" : " Records"));

        if (count == 0) {

            layoutEmptyHistory.setVisibility(View.VISIBLE);
            listViewBills.setVisibility(View.GONE);

        } else {

            layoutEmptyHistory.setVisibility(View.GONE);
            listViewBills.setVisibility(View.VISIBLE);
        }

        ArrayAdapter<String> adapter =
                new ArrayAdapter<String>(
                        this,
                        R.layout.list_item_bill,
                        R.id.textViewMonth,
                        months) {

                    @Override
                    public View getView(
                            int position,
                            View convertView,
                            ViewGroup parent) {

                        View row = super.getView(
                                position, convertView, parent);

                        TextView month = row.findViewById(
                                R.id.textViewMonth);

                        TextView cost = row.findViewById(
                                R.id.textViewFinalCost);

                        month.setText(months.get(position));

                        cost.setText(String.format(
                                Locale.US,
                                "RM %.2f",
                                costs.get(position)));

                        return row;
                    }
                };

        listViewBills.setAdapter(adapter);
    }

    private void openPage(Class<?> destination) {

        Intent intent = new Intent(this, destination);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);

        startActivity(intent);
        finish();
    }
}



