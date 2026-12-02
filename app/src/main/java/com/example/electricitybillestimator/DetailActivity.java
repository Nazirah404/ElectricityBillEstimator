package com.example.electricitybillestimator;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.Arrays;

public class DetailActivity extends AppCompatActivity {

    Spinner spinnerDetailMonth;
    EditText etDetailUnits, etDetailRebate;
    TextView tvDetailTotal, tvDetailFinal;
    Button btnEdit, btnUpdate, btnDelete;
    DataHelper dbHelper;
    int billId;

    String[] months = {"January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detail);
        setTitle("Bill Details");

        dbHelper = new DataHelper(this);
        //to retrieve selected bill ID passed from HistoryActivity
        billId = getIntent().getIntExtra("BILL_ID", -1);

        spinnerDetailMonth = findViewById(R.id.spinnerDetailMonth);
        etDetailUnits = findViewById(R.id.etDetailUnits);
        etDetailRebate = findViewById(R.id.etDetailRebate);
        tvDetailTotal = findViewById(R.id.tvDetailTotal);
        tvDetailFinal = findViewById(R.id.tvDetailFinal);
        btnEdit = findViewById(R.id.btnEdit);
        btnUpdate = findViewById(R.id.btnUpdate);
        btnDelete = findViewById(R.id.btnDelete);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, months);
        spinnerDetailMonth.setAdapter(adapter);

        // to load full bill details from database
        loadBillDetail();

        // to start with read only view mode
        setEditMode(false);

        // read only view mode change to edit view mode when the "Edit Record" button being press
        btnEdit.setOnClickListener(v -> {
            setEditMode(true);
            Toast.makeText(this, "Edit mode enabled", Toast.LENGTH_SHORT).show();
        });

        // recalculate and update record in SQLite
        btnUpdate.setOnClickListener(v -> updateBill());

        // To show confirmation dialog before deleting record
        btnDelete.setOnClickListener(v -> confirmDelete());
    }

    //to toggle between read only mode and edit mode
    private void setEditMode(boolean enabled) {
        spinnerDetailMonth.setEnabled(enabled);
        etDetailUnits.setEnabled(enabled);
        etDetailRebate.setEnabled(enabled);

        if (enabled) {
            btnEdit.setVisibility(View.GONE);
            btnUpdate.setVisibility(View.VISIBLE);
            etDetailUnits.requestFocus();
        } else {
            btnEdit.setVisibility(View.VISIBLE);
            btnUpdate.setVisibility(View.GONE);
        }
    }

    //query SQLite by ID and display all fields
    private void loadBillDetail() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM bills WHERE id = " + billId, null);

        if (cursor.moveToFirst()) {
            String month = cursor.getString(1);
            double units = cursor.getDouble(2);
            double rebate = cursor.getDouble(3);
            double totalCharges = cursor.getDouble(4);
            double finalCost = cursor.getDouble(5);

            int monthIndex = Arrays.asList(months).indexOf(month);
            if (monthIndex >= 0) spinnerDetailMonth.setSelection(monthIndex);

            etDetailUnits.setText(String.valueOf(units));
            etDetailRebate.setText(String.valueOf(rebate));
            tvDetailTotal.setText(String.format("Total Charges: RM %.2f", totalCharges));
            tvDetailFinal.setText(String.format("Final Cost After Rebate: RM %.2f", finalCost));
        }
        cursor.close();
    }

    // to validate edited values, recalculate charges, and run SQL update
    private void updateBill() {
        String unitsStr = etDetailUnits.getText().toString().trim();
        String rebateStr = etDetailRebate.getText().toString().trim();

        if (unitsStr.isEmpty()) {
            etDetailUnits.setError("Enter units (1 - 1000)");
            return;
        }
        if (rebateStr.isEmpty()) {
            etDetailRebate.setError("Enter rebate (0 - 5)");
            return;
        }

        double units = Double.parseDouble(unitsStr);
        double rebate = Double.parseDouble(rebateStr);

        if (units < 1 || units > 1000) {
            etDetailUnits.setError("Units must be 1 - 1000 kWh");
            return;
        }
        if (rebate < 0 || rebate > 5) {
            etDetailRebate.setError("Rebate must be 0% - 5%");
            return;
        }

        String month = spinnerDetailMonth.getSelectedItem().toString();
        double totalCharges = MainActivity.calculateBlockCharges(units);
        double finalCost = totalCharges - (totalCharges * (rebate / 100.0));

        SQLiteDatabase db = dbHelper.getWritableDatabase();
        String sql = "UPDATE bills SET month = '" + month + "', units = " + units +
                ", rebate = " + rebate + ", total_charges = " + totalCharges +
                ", final_cost = " + finalCost + " WHERE id = " + billId;
        db.execSQL(sql);

        tvDetailTotal.setText(String.format("Total Charges: RM %.2f", totalCharges));
        tvDetailFinal.setText(String.format("Final Cost After Rebate: RM %.2f", finalCost));

        // Lock fields back into View Mode after saving
        setEditMode(false);
        Toast.makeText(this, "Record updated & saved!", Toast.LENGTH_SHORT).show();
    }

    //to display AlertDialog confirmation before deleting the record
    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle("Delete Bill Record")
                .setMessage("Are you sure you want to delete this record?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    SQLiteDatabase db = dbHelper.getWritableDatabase();
                    db.execSQL("DELETE FROM bills WHERE id = " + billId);
                    Toast.makeText(this, "Record deleted!", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}