package com.dhruvpatel.aifitnesstracker;

import android.content.*;
import android.database.Cursor;
import android.database.sqlite.*;
import java.time.*;
import java.util.*;

final class TrainDb extends SQLiteOpenHelper {
    static final class Routine {
        final long id; final String name; final String[] moves;
        Routine(long id,String name,String[] moves){this.id=id;this.name=name;this.moves=moves;}
    }
    static final class Session {
        final long id, start, end; final String name; final String[] moves; final LocalDate date;
        Session(long id,long start,long end,String name,String[] moves,LocalDate date){
            this.id=id;this.start=start;this.end=end;this.name=name;this.moves=moves;this.date=date;
        }
    }
    TrainDb(Context c){super(c,"training.db",null,1);}
    @Override public void onConfigure(SQLiteDatabase d){d.setForeignKeyConstraintsEnabled(true);}
    @Override public void onCreate(SQLiteDatabase d){
        d.execSQL("CREATE TABLE routines (id INTEGER PRIMARY KEY, name TEXT NOT NULL, moves TEXT NOT NULL)");
        d.execSQL("CREATE TABLE sessions (id INTEGER PRIMARY KEY, start INTEGER NOT NULL, end INTEGER NOT NULL DEFAULT 0, day TEXT NOT NULL, name TEXT NOT NULL, moves TEXT NOT NULL)");
        d.execSQL("CREATE UNIQUE INDEX single_active ON sessions(end) WHERE end=0");
        d.execSQL("CREATE TABLE sets (id INTEGER PRIMARY KEY, session INTEGER NOT NULL REFERENCES sessions(id) ON DELETE CASCADE, move INTEGER NOT NULL, exercise TEXT NOT NULL, reps INTEGER NOT NULL CHECK(reps BETWEEN 1 AND 500), grams INTEGER NOT NULL CHECK(grams BETWEEN 0 AND 1000000))");
        d.execSQL("CREATE INDEX sets_session ON sets(session)");
        d.execSQL("CREATE INDEX sets_exercise ON sets(exercise)");
        add(d,"Push Day","Bench Press\nShoulder Press\nTriceps Pushdown");
        add(d,"Pull Day","Lat Pulldown\nDumbbell Row\nBiceps Curl");
        add(d,"Leg Day","Squat\nRomanian Deadlift\nCalf Raise");
        add(d,"Full Body","Goblet Squat\nDumbbell Row\nPush-Up");
    }
    @Override public void onUpgrade(SQLiteDatabase d,int oldVersion,int newVersion){
        throw new IllegalStateException("No migration for training database");
    }
    private void add(SQLiteDatabase d,String name,String moves){
        ContentValues v=new ContentValues();v.put("name",name);v.put("moves",moves);d.insertOrThrow("routines",null,v);
    }
    List<Routine> routines(){
        List<Routine> a=new ArrayList<>();
        try(Cursor c=getReadableDatabase().rawQuery("SELECT id,name,moves FROM routines ORDER BY id",null)){
            while(c.moveToNext())a.add(new Routine(c.getLong(0),c.getString(1),c.getString(2).split("\n")));
        }return a;
    }
    void saveRoutine(long id,String name,String[] moves) {
        SQLiteDatabase d=getWritableDatabase();String list=String.join("\n",moves);
        if(id==0) add(d,name,list);
        else {ContentValues v=new ContentValues();v.put("name",name);v.put("moves",list);
            d.update("routines",v,"id=?",new String[]{String.valueOf(id)});}
    }
    long start(Routine r,long time,LocalDate date){
        ContentValues v=new ContentValues();v.put("start",time);v.put("day",date.toString());
        v.put("name",r.name);v.put("moves",String.join("\n",r.moves));
        return getWritableDatabase().insertOrThrow("sessions",null,v);
    }
    private Session session(Cursor c){
        return new Session(c.getLong(0),c.getLong(1),c.getLong(2),c.getString(3),c.getString(4).split("\n"),LocalDate.parse(c.getString(5)));
    }
    Session active(){
        try(Cursor c=getReadableDatabase().rawQuery("SELECT id,start,end,name,moves,day FROM sessions WHERE end=0 LIMIT 1",null)){
            return c.moveToFirst()?session(c):null;
        }
    }
    List<Session> history(){
        List<Session> a=new ArrayList<>();
        try(Cursor c=getReadableDatabase().rawQuery("SELECT id,start,end,name,moves,day FROM sessions WHERE end>0 ORDER BY end DESC,id DESC",null)){
            while(c.moveToNext()) a.add(session(c));
        }return a;
    }
    void addSet(Session session,Training.Set s){
        ContentValues v=new ContentValues();v.put("session",session.id);v.put("move",s.move);
        v.put("exercise",Training.key(session.moves[s.move]));v.put("reps",s.reps);v.put("grams",s.grams);
        getWritableDatabase().insertOrThrow("sets",null,v);
    }
    List<Training.Set> sets(long id){
        List<Training.Set> a=new ArrayList<>();
        try(Cursor c=getReadableDatabase().rawQuery("SELECT move,reps,grams FROM sets WHERE session=? ORDER BY id",new String[]{Long.toString(id)})){
            while(c.moveToNext())a.add(new Training.Set(c.getInt(0),c.getInt(1),c.getInt(2)));
        }return a;
    }
    Training.Set previous(String name){
        try(Cursor c=getReadableDatabase().rawQuery("SELECT s.reps,s.grams FROM sets s JOIN sessions t ON t.id=s.session WHERE t.end>0 AND s.exercise=? ORDER BY t.end DESC,s.id DESC LIMIT 1",new String[]{Training.key(name)})){
            return c.moveToFirst()?new Training.Set(0,c.getInt(0),c.getInt(1)):null;
        }
    }
    int best(String name){
        try(Cursor c=getReadableDatabase().rawQuery("SELECT COALESCE(MAX(s.grams),0) FROM sets s JOIN sessions t ON t.id=s.session WHERE t.end>0 AND s.exercise=?",new String[]{Training.key(name)})){
            return c.moveToFirst()?c.getInt(0):0;
        }
    }
    Map<String,Integer> records(){
        Map<String,Integer> r=new LinkedHashMap<>();
        try(Cursor c=getReadableDatabase().rawQuery("SELECT s.exercise,MAX(s.grams) FROM sets s JOIN sessions t ON t.id=s.session WHERE t.end>0 AND s.grams>0 GROUP BY s.exercise ORDER BY s.exercise",null)){
            while(c.moveToNext())r.put(c.getString(0),c.getInt(1));
        }return r;
    }
    static final class Lift {
        final String day; final int grams;
        Lift(String day,int grams){this.day=day;this.grams=grams;}
    }
    List<Lift> liftTrend(String exercise){
        List<Lift> points=new ArrayList<>();
        try(Cursor c=getReadableDatabase().rawQuery(
            "SELECT t.day,MAX(s.grams) FROM sets s JOIN sessions t ON t.id=s.session"
            +" WHERE t.end>0 AND s.exercise=? AND s.grams>0 GROUP BY t.id,t.day,t.end"
            +" ORDER BY t.end DESC,t.id DESC LIMIT 6", new String[]{Training.key(exercise)})){
            while(c.moveToNext()) points.add(new Lift(c.getString(0),c.getInt(1)));
        }
        Collections.reverse(points);return points;
    }
    void finish(long id,long now){
        ContentValues v=new ContentValues();v.put("end",now);
        getWritableDatabase().update("sessions",v,"id=? AND end=0",new String[]{Long.toString(id)});
    }
    void discard(long id){getWritableDatabase().delete("sessions","id=? AND end=0",new String[]{Long.toString(id)});}
    void undo(long id,int move){
        getWritableDatabase().execSQL("DELETE FROM sets WHERE id=(SELECT MAX(id) FROM sets WHERE session=? AND move=?)",new Object[]{id,move});
    }
}
