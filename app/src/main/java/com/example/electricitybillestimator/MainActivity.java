package com.example.electricitybillestimator;

import android.content.Intent;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {
    Spinner spinnerMonth;
    EditText etUnits;
    RadioGroup rgRebate;
    Button btnCalculate, btnViewHistory, btnAbout;
    TextView tvTotalCharges, tvFinalCost;
    DataHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        //to set application name in the top title bar
        setTitle("Electricity Bill Estimator");

        dbHelper = new DataHelper(this);

        spinnerMonth = findViewById(R.id.spinnerMonth);
        etUnits = findViewById(R.id.etUnits);
        rgRebate = findViewById(R.id.rgRebate);
        btnCalculate = findViewById(R.id.btnCalculate);
        btnViewHistory = findViewById(R.id.btnViewHistory);
        btnAbout = findViewById(R.id.btnAbout);
        tvTotalCharges = findViewById(R.id.tvTotalCharges);
        tvFinalCost = findViewById(R.id.tvFinalCost);

        //to create the month dropdown spinner from January to December
        String[] months = {"January", "February", "March", "April", "May", "June",
                "July", "August", "September", "October", "November", "December"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, months);
        spinnerMonth.setAdapter(adapter);

        //calculate bill and save to SQLite when button is press
        btnCalculate.setOnClickListener(v -> calculateAndSave());
        //to navigate to other page which is history page
        btnViewHistory.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, HistoryActivity.class)));
        //to navigate to other page which is about page
        btnAbout.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, AboutActivity.class)));
    }

    //to validate input, calculate charges, display results, and insert into SQLite
    private void calculateAndSave() {
        String unitsStr = etUnits.getText().toString().trim();
        //to check if electricity unit field is empty
        if (unitsStr.isEmpty()) {
            etUnits.setError("Please enter electricity units (1 - 1000 kWh)");
            etUnits.requestFocus();
            return;
        }

        //to validate that electricity units are withing 1 to 1000kwh
        double units = Double.parseDouble(unitsStr);
        if (units < 1 || units > 1000) {
            etUnits.setError("Units must be between 1 and 1000 kWh");
            etUnits.requestFocus();
            return;
        }

        //to get selected month and rebate percentage
        String month = spinnerMonth.getSelectedItem().toString();
        double rebatePercent = getSelectedRebate();
        //to calculate tiered block charges and final cost after rebate deduction
        double totalCharges = calculateBlockCharges(units);
        double finalCost = totalCharges - (totalCharges * (rebatePercent / 100.0));

        //to display formatted results on the same page
        tvTotalCharges.setText(String.format("Total Charges: RM %.2f", totalCharges));
        tvFinalCost.setText(String.format("Final Cost After Rebate: RM %.2f", finalCost));

        //to save all inputs and calculated outputs into the local SQLite database
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        String sql = "INSERT INTO bills (month, units, rebate, total_charges, final_cost) VALUES ('" +
                month + "', " + units + ", " + rebatePercent + ", " + totalCharges + ", " + finalCost + ");";
        db.execSQL(sql);

        //Show confirmation notice to user
        Toast.makeText(this, "Calculated & saved for " + month + "!", Toast.LENGTH_SHORT).show();
    }

    //To get rebate percentage based on the selected button from 0% - 5%
    private double getSelectedRebate() {
        int selectedId = rgRebate.getCheckedRadioButtonId();
        if (selectedId == R.id.rb1) return 1.0;
        if (selectedId == R.id.rb2) return 2.0;
        if (selectedId == R.id.rb3) return 3.0;
        if (selectedId == R.id.rb4) return 4.0;
        if (selectedId == R.id.rb5) return 5.0;
        return 0.0;
    }

    //to calculate electricity charges based on tiered kWh blocks
    public static double calculateBlockCharges(double units) {
        if (units <= 200) {
            return units * 0.218;
        } else if (units <= 300) {
            return (200 * 0.218) + ((units - 200) * 0.334);
        } else if (units <= 600) {
            return (200 * 0.218) + (100 * 0.334) + ((units - 300) * 0.516);
        } else {
            return (200 * 0.218) + (100 * 0.334) + (300 * 0.516) + ((units - 600) * 0.546);
        }
    }
}