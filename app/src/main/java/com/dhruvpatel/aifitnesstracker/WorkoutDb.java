package com.dhruvpatel.aifitnesstracker;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

final class WorkoutDb extends SQLiteOpenHelper {
    WorkoutDb(Context context) { super(context, "workouts.db", null, 1); }
    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE workouts (id INTEGER PRIMARY KEY, day TEXT NOT NULL, name TEXT NOT NULL,"
                + " type TEXT NOT NULL, minutes INTEGER NOT NULL CHECK(minutes BETWEEN 1 AND 600),"
                + " effort INTEGER NOT NULL CHECK(effort BETWEEN 1 AND 5), notes TEXT NOT NULL)");
        db.execSQL("CREATE INDEX workout_day ON workouts(day)");
    }
    @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        throw new IllegalStateException("No database migration available");
    }
    List<Workout> all() {
        List<Workout> result = new ArrayList<>();
        try (Cursor c = getReadableDatabase().query("workouts",
                new String[]{"id","day","name","type","minutes","effort","notes"},
                null,null,null,null,"day DESC, id DESC")) {
            while(c.moveToNext()) result.add(new Workout(c.getLong(0), LocalDate.parse(c.getString(1)),
                    c.getString(2), c.getString(3), c.getInt(4), c.getInt(5), c.getString(6)));
        }
        return result;
    }
    void save(Workout w) {
        ContentValues v = new ContentValues();
        v.put("day",w.date.toString()); v.put("name",w.name); v.put("type",w.type);
        v.put("minutes",w.minutes); v.put("effort",w.effort); v.put("notes",w.notes);
        SQLiteDatabase db = getWritableDatabase();
        if(w.id == 0) db.insertOrThrow("workouts",null,v);
        else if(db.update("workouts",v,"id=?",new String[]{Long.toString(w.id)}) != 1)
            throw new IllegalStateException("Workout no longer exists.");
    }
    boolean remove(long id) {
        return getWritableDatabase().delete("workouts","id=?",new String[]{Long.toString(id)}) == 1;
    }
}
