package com.example.myapplication;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "faceDB.db";
    private static final int DB_VERSION = 2;

    public static final String TABLE_USERS = "users";
    public static final String TABLE_USERS2 = "users2";
    public static final String COL_ID = "id";
    public static final String COL_CEDULA = "cedula",COL_NOMBRE = "nombre";
    public static final String COL_EMBEDDING = "embedding";

    public DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {

        String CREATE_TABLE = "CREATE TABLE " + TABLE_USERS + " (" +
                COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_CEDULA + " TEXT, " +
                COL_NOMBRE + " TEXT, " +
                COL_EMBEDDING + " TEXT)";

        db.execSQL(CREATE_TABLE);

         CREATE_TABLE = "CREATE TABLE " + TABLE_USERS2 + " (" +
                COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_CEDULA + " TEXT, " +
                COL_NOMBRE + " TEXT, " +
                COL_EMBEDDING + " TEXT)";

        db.execSQL(CREATE_TABLE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_USERS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_USERS2);
        onCreate(db);
    }
}