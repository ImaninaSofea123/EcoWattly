package com.example.ecowattly;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "EcoWattly.db";
    private static final int DB_VERSION = 2;
    private static final String TABLE = "bills";

    public DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        createBillsTable(db);
    }

    private void createBillsTable(SQLiteDatabase db) {
        db.execSQL(
                "CREATE TABLE " + TABLE + " (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "month TEXT NOT NULL, " +
                        "unit INTEGER NOT NULL, " +
                        "total_charges REAL NOT NULL, " +
                        "rebate REAL NOT NULL, " +
                        "final_cost REAL NOT NULL)"
        );
    }

    @Override
    public void onUpgrade(SQLiteDatabase db,
                          int oldVersion, int newVersion) {

        if (oldVersion < 2) {
            db.beginTransaction();

            try {
                db.execSQL(
                        "CREATE TABLE bills_new (" +
                                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                                "month TEXT NOT NULL, " +
                                "unit INTEGER NOT NULL, " +
                                "total_charges REAL NOT NULL, " +
                                "rebate REAL NOT NULL, " +
                                "final_cost REAL NOT NULL)"
                );

                db.execSQL(
                        "INSERT INTO bills_new " +
                                "(id, month, unit, total_charges, rebate, final_cost) " +
                                "SELECT id, month, unit, total_charges, rebate, final_cost " +
                                "FROM " + TABLE
                );

                db.execSQL("DROP TABLE " + TABLE);
                db.execSQL("ALTER TABLE bills_new RENAME TO " + TABLE);

                db.setTransactionSuccessful();

            } finally {
                db.endTransaction();
            }
        }
    }

    public long insertBill(String month, int unit,
                           double total, double rebate,
                           double finalCost) {

        ContentValues values = new ContentValues();
        values.put("month", month);
        values.put("unit", unit);
        values.put("total_charges", total);
        values.put("rebate", rebate);
        values.put("final_cost", finalCost);

        return getWritableDatabase().insert(TABLE, null, values);
    }

    public Cursor getAllBills() {
        return getReadableDatabase().rawQuery(
                "SELECT * FROM " + TABLE + " ORDER BY id DESC",
                null
        );
    }

    public Cursor getBillById(long id) {
        return getReadableDatabase().rawQuery(
                "SELECT * FROM " + TABLE + " WHERE id = ?",
                new String[]{String.valueOf(id)}
        );
    }

    public int updateBill(long id, String month,
                          int unit, double total,
                          double rebate, double finalCost) {

        ContentValues values = new ContentValues();
        values.put("month", month);
        values.put("unit", unit);
        values.put("total_charges", total);
        values.put("rebate", rebate);
        values.put("final_cost", finalCost);

        return getWritableDatabase().update(
                TABLE,
                values,
                "id = ?",
                new String[]{String.valueOf(id)}
        );
    }

    public int deleteBill(long id) {
        return getWritableDatabase().delete(
                TABLE,
                "id = ?",
                new String[]{String.valueOf(id)}
        );
    }
}
