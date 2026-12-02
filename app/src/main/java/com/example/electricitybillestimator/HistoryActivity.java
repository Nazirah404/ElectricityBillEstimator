package com.example.electricitybillestimator;

import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;

public class HistoryActivity extends AppCompatActivity {

    ListView listViewBills;
    DataHelper dbHelper;
    ArrayList<String> displayList;
    ArrayList<Integer> billIds;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);
        setTitle("Saved Electricity Bills");

        listViewBills = findViewById(R.id.listViewBills);
        dbHelper = new DataHelper(this);

        // to open DetailActivity when a saved bill button being press
        listViewBills.setOnItemClickListener((parent, view, position, id) -> {
            int selectedBillId = billIds.get(position);
            Intent intent = new Intent(HistoryActivity.this, DetailActivity.class);
            intent.putExtra("BILL_ID", selectedBillId);
            startActivity(intent);
        });
    }

    //to refresh the ListView whenever returning from DetailActivity
    @Override
    protected void onResume() {
        super.onResume();
        loadBills();
    }

    //to fetch month and final cost from SQLite and populate the ListView
    private void loadBills() {
        displayList = new ArrayList<>();
        billIds = new ArrayList<>();

        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT id, month, final_cost FROM bills", null);

        if (cursor.moveToFirst()) {
            do {
                int id = cursor.getInt(0);
                String month = cursor.getString(1);
                double finalCost = cursor.getDouble(2);

                //to display month and final cost only as required
                billIds.add(id);
                displayList.add(String.format("%s  —  RM %.2f", month, finalCost));
            } while (cursor.moveToNext());
        } else {
            Toast.makeText(this, "No saved bills yet.", Toast.LENGTH_SHORT).show();
        }
        cursor.close();

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1, displayList);
        listViewBills.setAdapter(adapter);
    }
}