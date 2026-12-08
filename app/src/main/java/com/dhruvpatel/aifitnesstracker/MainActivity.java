package com.dhruvpatel.aifitnesstracker;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public final class MainActivity extends Activity {
    private static final int BLUE=0xff174bd1, NAVY=0xff13264b, MUTED=0xff485d7c, WHITE=Color.WHITE,
            LINE=0xffdce6f6, ICE=0xffeaf1ff, PALE=0xffc9daff;
    private static final String[] TYPES={"Strength","Cardio","Mobility","Sport","Other"};
    private static final String[] EFFORT={"1 · Very easy","2 · Easy","3 · Moderate","4 · Hard","5 · Very hard"};
    private static final String[] TABS={"Overview","History","AI Coach"};
    private final DateTimeFormatter stamp=DateTimeFormatter.ofPattern("dd MMM yyyy",Locale.ENGLISH);
    private WorkoutDb db;
    private LinearLayout content, nav;
    private ScrollView scroll;
    private int tab;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_main);
        View root=findViewById(R.id.root);
        if(Build.VERSION.SDK_INT>=35) {
            root.setOnApplyWindowInsetsListener((view, insets) -> {
                android.graphics.Insets p=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
                view.setPadding(p.left,p.top,p.right,p.bottom);
                return insets;
            });
            root.requestApplyInsets();
        }
        content=findViewById(R.id.content); nav=findViewById(R.id.nav); scroll=findViewById(R.id.scroll);
        db=new WorkoutDb(this);
        tab=state==null ? 0 : state.getInt("tab");
        render();
    }
    @Override protected void onResume() {
        super.onResume();
        if (db!=null) render();
    }
    @Override protected void onSaveInstanceState(Bundle b) { b.putInt("tab",tab); super.onSaveInstanceState(b); }
    @Override protected void onDestroy() { if(db!=null) db.close(); super.onDestroy(); }

    private int dp(float n) { return Math.round(n*getResources().getDisplayMetrics().density); }
    private GradientDrawable surface(int color,int radius,int stroke) {
        GradientDrawable d=new GradientDrawable();
        d.setColor(color); d.setCornerRadius(dp(radius)); if(stroke!=0) d.setStroke(dp(1),stroke); return d;
    }
    private LinearLayout vertical() { LinearLayout l=new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
    private TextView text(String s,int size,int color,boolean bold) {
        TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        t.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));
        return t;
    }
    private void below(LinearLayout parent, View v,int mt) {
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.topMargin=dp(mt); parent.addView(v,lp);
    }
    private void line(LinearLayout parent,String s,int size,int color,boolean bold,int mt) {
        below(parent,text(s,size,color,bold),mt);
    }
    private LinearLayout card(LinearLayout parent,int color,int margin) {
        LinearLayout l=vertical(); l.setPadding(dp(16),dp(15),dp(16),dp(15));
        l.setBackground(surface(color,20,color==WHITE?LINE:0)); below(parent,l,margin); return l;
    }
    private Button button(String label,boolean main,Runnable action) {
        Button b=new Button(this); b.setText(label); b.setAllCaps(false); b.setTextSize(14);
        b.setTextColor(main?WHITE:BLUE); b.setMinHeight(dp(48)); b.setMinimumHeight(dp(48));
        b.setPadding(dp(8),dp(8),dp(8),dp(8)); b.setGravity(Gravity.CENTER);
        b.setBackground(new android.graphics.drawable.RippleDrawable(ColorStateList.valueOf(0x337a9df4),
                surface(main?BLUE:ICE,14,0),null));
        b.setOnClickListener(v->action.run()); return b;
    }
    private void render() {
        List<Workout> logs=db.all(); LocalDate today=LocalDate.now();
        content.removeAllViews(); nav.removeAllViews();
        line(content,"AI FITNESS TRACKER",12,BLUE,true,20);
        if(tab==0) dashboard(logs,today); else if(tab==1) history(logs); else coach(logs,today);
        for(int i=0;i<TABS.length;i++){
            final int dest=i; Button b=button(TABS[i],i==tab,()->{tab=dest;render();scroll.scrollTo(0,0);});
            b.setSelected(i==tab);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);
            lp.leftMargin=dp(3);lp.rightMargin=dp(3);nav.addView(b,lp);
        }
    }
    private void dashboard(List<Workout> logs,LocalDate today) {
        line(content,"Training overview",31,NAVY,true,6);
        line(content,today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM",Locale.ENGLISH)),14,MUTED,false,3);
        LinearLayout hero=card(content,BLUE,20);
        int[] week=Coach.minutesByDay(logs,today,7);
        int sessions=Coach.count(logs,today,7), mins=Arrays.stream(week).sum();
        line(hero,"LAST 7 DAYS",12,PALE,true,0);
        line(hero,mins+" min",36,WHITE,true,7);
        line(hero,sessions+(sessions==1?" workout logged":" workouts logged"),15,WHITE,false,3);
        below(content,button("+ Log a workout",true,()->editor(null)),14);
        LinearLayout progress=card(content,WHITE,14);
        line(progress,"Activity by day",18,NAVY,true,0);
        line(progress,"Minutes logged over the last 7 days",13,MUTED,false,3);
        chart(progress,week,today);
        LinearLayout recent=card(content,WHITE,14);
        line(recent,"Most recent workout",18,NAVY,true,0);
        if(logs.isEmpty()) line(recent,"Nothing logged yet. Add a workout to start tracking.",14,MUTED,false,6);
        else {
            Workout w=logs.get(0);
            line(recent,w.name+" · "+w.minutes+" min",16,NAVY,true,6);
            line(recent,w.type+"  •  "+w.date.format(stamp),13,MUTED,false,4);
            below(recent,button("Open history",false,()->{tab=1;render();scroll.scrollTo(0,0);}),10);
        }
    }
    private void chart(LinearLayout parent,int[] values,LocalDate today) {
        LinearLayout row=new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL);
        int max=Math.max(1,Arrays.stream(values).max().orElse(1));
        for(int i=0;i<values.length;i++){
            LinearLayout col=vertical();col.setGravity(Gravity.CENTER_HORIZONTAL|Gravity.BOTTOM);
            TextView amount=text(Integer.toString(values[i]),11,MUTED,true);amount.setGravity(Gravity.CENTER);
            col.addView(amount,new LinearLayout.LayoutParams(-1,-2));
            View b=new View(this); b.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            b.setBackground(surface(values[i]>0?BLUE:LINE,5,0));
            LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(dp(14),dp(Math.max(3,58f*values[i]/max)));
            bp.topMargin=dp(3); col.addView(b,bp);
            LocalDate day=today.minusDays(values.length-1L-i);
            TextView label=text(day.format(DateTimeFormatter.ofPattern("EEEEE",Locale.ENGLISH)),11,MUTED,false);
            label.setGravity(Gravity.CENTER);
            col.addView(label,new LinearLayout.LayoutParams(-1,-2));
            col.setContentDescription(day.format(stamp)+": "+values[i]+" minutes");
            col.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
            row.addView(col,new LinearLayout.LayoutParams(0,-2,1));
        }
        row.setGravity(Gravity.BOTTOM);
        below(parent,row,10);
    }
    private void history(List<Workout> logs) {
        line(content,"Workout history",31,NAVY,true,6);
        line(content,logs.size()+(logs.size()==1?" workout":" workouts")+" saved on this device",14,MUTED,false,3);
        below(content,button("+ Log a workout",true,()->editor(null)),16);
        if(logs.isEmpty()){
            LinearLayout blank=card(content,WHITE,16);
            line(blank,"Your log is empty",18,NAVY,true,0);
            line(blank,"Add your first workout to see it here.",14,MUTED,false,5);return;
        }
        for(Workout w:logs){
            LinearLayout item=card(content,WHITE,12);
            line(item,w.name,18,NAVY,true,0);
            line(item,w.type+" • "+w.minutes+" min • Effort "+w.effort+"/5",14,MUTED,false,5);
            line(item,w.date.format(stamp),13,MUTED,false,3);
            if(!w.notes.isEmpty()) line(item,w.notes,14,NAVY,false,7);
            LinearLayout actions=new LinearLayout(this);
            actions.addView(button("Edit",false,()->editor(w)),new LinearLayout.LayoutParams(0,-2,1));
            LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(0,-2,1); rp.leftMargin=dp(8);
            actions.addView(button("Delete",false,()->confirmDelete(w)),rp);
            below(item,actions,9);
        }
    }
    private void confirmDelete(Workout w) {
        new AlertDialog.Builder(this).setTitle("Delete this workout?")
            .setMessage("This removes “"+w.name+"” from your history.")
            .setNegativeButton("Cancel",null).setPositiveButton("Delete",(d,which)->{
                try {
                    boolean removed=db.remove(w.id); render();
                    Toast.makeText(this,removed?"Workout deleted":"Workout already removed",Toast.LENGTH_SHORT).show();
                } catch(RuntimeException e) { Toast.makeText(this,"Couldn’t delete the workout.",Toast.LENGTH_SHORT).show(); }
            }).show();
    }
    private void coach(List<Workout> logs,LocalDate today) {
        line(content,"AI Coach",31,NAVY,true,6);
        line(content,"On-device insights from your workout log.",14,MUTED,false,3);
        LinearLayout hero=card(content,BLUE,20);
        Coach.Estimate e=Coach.estimate(logs,today);
        line(hero,"TRAINING PATTERN",12,PALE,true,0);
        if(e.ready()) {
            line(hero,"About "+e.minutes+" min",32,WHITE,true,7);
            line(hero,"Estimated total for your next active day",15,WHITE,false,4);
            line(hero,e.trend+" • "+e.samples+" recent active days",14,WHITE,true,8);
        } else {
            line(hero,"Learning your pattern",23,WHITE,true,7);
            line(hero,e.samples+" of 4 workout days logged in the last 28 days.",15,WHITE,false,6);
        }
        LinearLayout explain=card(content,WHITE,14);
        line(explain,"How it works",18,NAVY,true,0);
        line(explain,"A small trend model learns from the minutes you log. The estimate describes your recent pattern; it isn’t a workout target or medical advice.",14,MUTED,false,6);
        LinearLayout privacy=card(content,WHITE,14);
        line(privacy,"Private by design",18,NAVY,true,0);
        line(privacy,"Your log stays on this device. No account, internet, or API key needed.",14,MUTED,false,6);
        if(!e.ready()) below(content,button("+ Log a workout",false,()->editor(null)),14);
    }
    private EditText input(String hint,String initial,int inputType,int limit) {
        EditText e=new EditText(this);e.setInputType(inputType);e.setTextSize(16);e.setTextColor(NAVY);
        e.setHintTextColor(MUTED);e.setHint(hint);e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(limit)});
        e.setText(initial); return e;
    }
    private Spinner spinner(String[] options,int selected) {
        Spinner s=new Spinner(this);
        ArrayAdapter<String> a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,options);
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        s.setAdapter(a); s.setSelection(Math.max(0,selected)); s.setMinimumHeight(dp(48)); return s;
    }
    private void editor(Workout w) {
        LinearLayout form=vertical(); form.setPadding(dp(20),0,dp(20),dp(8));
        ScrollView pane=new ScrollView(this);pane.addView(form);
        LocalDate today=LocalDate.now();
        LocalDate[] date={w==null?today:w.date};
        EditText name=input("e.g. Evening walk",w==null?"":w.name,InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES,60);
        EditText mins=input("1 to 600",w==null?"":Integer.toString(w.minutes),InputType.TYPE_CLASS_NUMBER,3);
        EditText notes=input("Optional notes",w==null?"":w.notes,InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES,240);
        Spinner type=spinner(TYPES,w==null?0:Arrays.asList(TYPES).indexOf(w.type));
        Spinner effort=spinner(EFFORT,w==null?2:w.effort-1);
        Button pick=button(date[0].format(stamp),false,()->{});
        pick.setOnClickListener(v->{
            LocalDate d=date[0]; DatePickerDialog picker=new DatePickerDialog(this,(p,y,m,day)->{
                date[0]=LocalDate.of(y,m+1,day);pick.setText(date[0].format(stamp));
            },d.getYear(),d.getMonthValue()-1,d.getDayOfMonth());
            picker.getDatePicker().setMaxDate(System.currentTimeMillis());picker.show();
        });
        line(form,"Workout name",14,NAVY,true,7); below(form,name,0);
        line(form,"Type",14,NAVY,true,8); below(form,type,0);
        line(form,"Duration (minutes)",14,NAVY,true,8); below(form,mins,0);
        line(form,"Perceived effort",14,NAVY,true,8); below(form,effort,0);
        line(form,"Date",14,NAVY,true,8); below(form,pick,4);
        line(form,"Notes",14,NAVY,true,8); below(form,notes,0);
        AlertDialog d=new AlertDialog.Builder(this).setTitle(w==null?"Log workout":"Edit workout").setView(pane)
                .setNegativeButton("Cancel",null).setPositiveButton("Save",null).create();
        d.setOnShowListener(dialog->{
            d.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN
                    |android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
                String title=name.getText().toString().trim();
                if(title.isEmpty()){name.setError("Enter a workout name");name.requestFocus();return;}
                int value=0;
                try { value=Integer.parseInt(mins.getText().toString().trim()); } catch(NumberFormatException ignored){}
                if(value<1 || value>600){mins.setError("Enter 1–600 minutes");mins.requestFocus();return;}
                try {
                    db.save(new Workout(w==null?0:w.id,date[0],title,(String)type.getSelectedItem(),value,
                        effort.getSelectedItemPosition()+1,notes.getText().toString().trim()));
                    d.dismiss();render();
                    Toast.makeText(this,"Workout saved",Toast.LENGTH_SHORT).show();
                } catch(RuntimeException e) { Toast.makeText(this,"Couldn’t save the workout.",Toast.LENGTH_SHORT).show(); }
            });
        });
        d.show();
    }
}
