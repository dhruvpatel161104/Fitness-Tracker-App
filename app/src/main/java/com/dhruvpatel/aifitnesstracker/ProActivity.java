package com.dhruvpatel.aifitnesstracker;

import android.app.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

public final class ProActivity extends Activity {
    private static final int BG=0xff0d1224, CARD=0xff151d33, STROKE=0xff2a3655, INK=0xfff1f3ff,
        MUTED=0xffadb9d4, BLUE=0xffabb9ff, DARK=0xff15224f, LIME=0xffd8fa88, CHIP=0xff202b49;
    private static final DateTimeFormatter DATE=DateTimeFormatter.ofPattern("d MMM yyyy",Locale.ENGLISH);
    private static final String[] TABS={"Today","Train","Progress","Coach"};
    private final Handler handler=new Handler(Looper.getMainLooper());
    private SharedPreferences prefs;
    private TrainDb db;
    private LinearLayout body, nav;
    private ScrollView scroll;
    private TextView timer, elapsed;
    private int tab, move;
    private long activeStart, activeId;
    private Runnable tick=new Runnable(){public void run(){refreshClocks();handler.postDelayed(this,250);}};
    @Override public void onCreate(Bundle state){
        super.onCreate(state);setContentView(R.layout.activity_pro);
        getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(CARD);
        View root=findViewById(R.id.pro_root);
        if(Build.VERSION.SDK_INT>=35){
            root.setOnApplyWindowInsetsListener((v,insets)->{
                InsetsHolder.apply(v,insets);return insets;
            });root.requestApplyInsets();
        }
        body=findViewById(R.id.pro_body);nav=findViewById(R.id.pro_nav);scroll=findViewById(R.id.pro_scroll);
        prefs=getSharedPreferences("training_ui",MODE_PRIVATE);db=new TrainDb(this);
        tab=state==null?(db.active()==null?0:1):state.getInt("tab");
        move=state==null?0:state.getInt("move");render();
    }
    private static final class InsetsHolder {
        static void apply(View v,WindowInsets w){
            android.graphics.Insets p=w.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            v.setPadding(p.left,p.top,p.right,p.bottom);
        }
    }
    @Override protected void onResume(){super.onResume();if(db!=null)render();handler.removeCallbacks(tick);handler.post(tick);}
    @Override protected void onPause(){handler.removeCallbacks(tick);super.onPause();}
    @Override protected void onDestroy(){handler.removeCallbacks(tick);if(db!=null)db.close();super.onDestroy();}
    @Override protected void onSaveInstanceState(Bundle state){state.putInt("tab",tab);state.putInt("move",move);super.onSaveInstanceState(state);}
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private LinearLayout vertical(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private GradientDrawable box(int c,int radius,int edge){
        GradientDrawable g=new GradientDrawable();g.setColor(c);g.setCornerRadius(dp(radius));
        if(edge!=0)g.setStroke(dp(1),edge);return g;
    }
    private TextView text(String s,int sp,int color,boolean weight){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(sp);t.setTextColor(color);
        t.setTypeface(Typeface.create(weight?"sans-serif-medium":"sans-serif",Typeface.NORMAL));return t;
    }
    private void below(LinearLayout l,View v,int margin){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(margin);l.addView(v,p);
    }
    private TextView line(LinearLayout l,String s,int sp,int color,boolean bold,int gap){
        TextView t=text(s,sp,color,bold);below(l,t,gap);return t;
    }
    private Button action(String label,boolean primary,Runnable fn){
        Button b=new Button(this);
        b.setText(label);b.setAllCaps(false);b.setTextColor(primary?DARK:INK);b.setTextSize(14);
        b.setMinHeight(dp(48));b.setMinimumHeight(dp(48));b.setPadding(dp(7),dp(7),dp(7),dp(7));
        b.setGravity(Gravity.CENTER);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33ffffff),box(primary?BLUE:CHIP,16,0),null));
        b.setOnClickListener(v->fn.run());return b;
    }
    private void pair(LinearLayout target,View left,View right,int margin){
        LinearLayout row=new LinearLayout(this);
        row.addView(left,new LinearLayout.LayoutParams(0,-2,1));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.leftMargin=dp(8);row.addView(right,p);
        below(target,row,margin);
    }
    private LinearLayout card(LinearLayout l,int c,int gap){
        LinearLayout panel=vertical();panel.setPadding(dp(16),dp(15),dp(16),dp(15));panel.setBackground(box(c,22,STROKE));
        below(l,panel,gap);return panel;
    }
    private void jump(int page){tab=page;render();scroll.scrollTo(0,0);}
    private void head(String label,String title,String sub){
        TextView tag=line(body,label,12,BLUE,true,20);tag.setLetterSpacing(.13f);
        TextView name=line(body,title,33,INK,true,5);if(Build.VERSION.SDK_INT>=28) name.setAccessibilityHeading(true);
        line(body,sub,14,MUTED,false,5);
    }
    private void render(){
        body.removeAllViews();nav.removeAllViews();timer=null;elapsed=null;
        TrainDb.Session live=db.active();
        List<TrainDb.Session> done=db.history();
        if(tab==0)today(live,done);else if(tab==1){if(live==null)train();else live(live);}
        else if(tab==2)progress(done);else coach(done);
        for(int i=0;i<TABS.length;i++){
            final int t=i;Button b=action(TABS[i],i==tab,()->jump(t));b.setSelected(i==tab);
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.leftMargin=dp(3);p.rightMargin=dp(3);nav.addView(b,p);
        }
        refreshClocks();
    }
    private int[] days(List<TrainDb.Session> all,LocalDate monday){
        int[] days=new int[7];for(TrainDb.Session s:all){int i=Training.weekIndex(s.date,monday);if(i>=0)days[i]++;}return days;
    }
    private int goal(){return prefs.getInt("goal",3);}
    private void today(TrainDb.Session live,List<TrainDb.Session> done){
        head("AI FITNESS TRACKER","Ready to train?","Your training space • Offline");
        LocalDate monday=Training.monday(LocalDate.now());
        int total=Arrays.stream(days(done,monday)).sum(), goal=goal();
        LinearLayout hero=card(body,0xff202f57,18);
        GradientDrawable gradient=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff334982,0xff202747});
        gradient.setCornerRadius(dp(22)); hero.setBackground(gradient);
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout words=vertical();line(words,"WEEKLY TARGET",11,BLUE,true,0);
        line(words,total+" of "+goal,32,INK,true,4);line(words,"workouts this week",13,INK,false,2);
        row.addView(words,new LinearLayout.LayoutParams(0,-2,1));
        Ring ring=new Ring(total,goal);row.addView(ring,new LinearLayout.LayoutParams(dp(88),dp(88)));
        below(hero,row,0);
        below(hero,action(live==null?"Start workout":"Resume workout",true,()->jump(1)),13);
        LinearLayout focus=card(body,CARD,13);
        line(focus,"YOUR TRAINING",11,BLUE,true,0);
        line(focus,live==null?"Pick up where you left off":live.name,21,INK,true,5);
        String sub=live!=null?"Your session and completed sets are saved locally.":done.isEmpty()?
            "Pick a routine and log your first set.": "Last trained: "+done.get(0).name+" · "+done.get(0).date.format(DATE);
        line(focus,sub,14,MUTED,false,5);
        pair(focus,action("Routines",false,()->jump(1)),action("Weekly goal",false,this::setGoal),11);
        LinearLayout note=card(body,CARD,13);
        line(note,"TRAIN. TRACK. REPEAT.",11,LIME,true,0);
        line(note,"Log your reps and weight as you go, then compare your next session.",15,INK,true,5);
    }
    private final class Ring extends View {
        final int total,goal; final Paint p=new Paint(3);
        Ring(int total,int goal){super(ProActivity.this);this.total=total;this.goal=goal;
            setContentDescription(total+" of "+goal+" workouts this week");}
        @Override protected void onDraw(Canvas c){
            float x=getWidth()/2f,y=getHeight()/2f,r=Math.min(x,y)-dp(7);
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(7));p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(0xff4e5e8c);c.drawCircle(x,y,r,p);
            p.setColor(total>=goal?LIME:BLUE);if(total>0)c.drawArc(x-r,y-r,x+r,y+r,-90,(float)Math.min(360,360.0*total/goal),false,p);
            p.setStyle(Paint.Style.FILL);p.setTextAlign(Paint.Align.CENTER);p.setTypeface(Typeface.create("sans-serif-medium",0));p.setTextSize(dp(19));
            c.drawText((int)Math.min(100,Math.round(100.0*total/goal))+"%",x,y-(p.ascent()+p.descent())/2,p);
        }
    }
    private void setGoal(){
        String[] options={"1 workout","2 workouts","3 workouts","4 workouts","5 workouts","6 workouts","7 workouts"};
        new AlertDialog.Builder(this).setTitle("Weekly workout goal").setSingleChoiceItems(options,goal()-1,(d,n)->{
            prefs.edit().putInt("goal",n+1).apply();d.dismiss();render();
        }).setNegativeButton("Cancel",null).show();
    }
    private void train(){
        head("TRAIN","Your routines","Pick a template or build your own.");
        below(body,action("+ New routine",true,()->editRoutine(null)),15);
        for(TrainDb.Routine r:db.routines()){
            LinearLayout c=card(body,CARD,12);line(c,r.moves.length+" EXERCISES",11,BLUE,true,0);
            line(c,r.name,23,INK,true,4);line(c,String.join("  ·  ",r.moves),14,MUTED,false,4);
            pair(c,action("Start",true,()->{
                db.start(r,System.currentTimeMillis(),LocalDate.now()); move=0;jump(1);
            }),action("Edit",false,()->editRoutine(r)),11);
        }
    }
    private EditText field(String value,String hint,int type,int max){
        EditText e=new EditText(this);e.setTextColor(INK);e.setHintTextColor(MUTED);e.setTextSize(16);
        e.setInputType(type);e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(max)});e.setText(value);e.setHint(hint);
        return e;
    }
    private LinearLayout dialogBox(){
        LinearLayout l=vertical();l.setPadding(dp(20),dp(5),dp(20),dp(8));return l;
    }
    private void editRoutine(TrainDb.Routine old){
        LinearLayout l=dialogBox();
        EditText title=field(old==null?"":old.name,"e.g. Upper Body",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_WORDS,50);
        EditText moves=field(old==null?"":String.join("\n",old.moves),"One exercise per line",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE|InputType.TYPE_TEXT_FLAG_CAP_WORDS,700);
        moves.setMinLines(3);moves.setMaxLines(6);
        line(l,"Routine name",14,INK,true,5);below(l,title,2);
        line(l,"Exercises",14,INK,true,9);below(l,moves,2);
        dialog(old==null?"New routine":"Edit routine",l,"Save",d->{
            String name=title.getText().toString().trim();if(name.isEmpty()){title.setError("Enter a routine name");return;}
            ArrayList<String> cleaned=new ArrayList<>();HashSet<String> seen=new HashSet<>();
            for(String raw:moves.getText().toString().split("\n")){
                String m=raw.trim();if(m.isEmpty())continue;
                if(m.length()>50 || !seen.add(Training.key(m))){moves.setError("Use unique names, up to 50 characters each.");return;}
                cleaned.add(m);
            }
            if(cleaned.isEmpty()||cleaned.size()>12){moves.setError("Enter 1 to 12 exercises.");return;}
            db.saveRoutine(old==null?0:old.id,name,cleaned.toArray(new String[0]));d.dismiss();render();
        });
    }
    interface Confirm {void run(AlertDialog d);}
    private void dialog(String title,LinearLayout form,String label,Confirm operation){
        ScrollView container=new ScrollView(this);container.addView(form);
        AlertDialog d=new AlertDialog.Builder(this).setTitle(title).setView(container).setNegativeButton("Cancel",null).setPositiveButton(label,null).create();
        d.setOnShowListener(v->d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b->operation.run(d)));d.show();
    }
    private void live(TrainDb.Session s){
        activeStart=s.start;activeId=s.id;move=Math.max(0,Math.min(move,s.moves.length-1));
        List<Training.Set> all=db.sets(s.id);String name=s.moves[move];
        head("LIVE WORKOUT",s.name,"Exercise "+(move+1)+" of "+s.moves.length+"  •  "+all.size()+(all.size()==1?" set logged":" sets logged"));
        LinearLayout panel=card(body,0xff202f57,16);
        line(panel,"SESSION IN PROGRESS",11,BLUE,true,0);
        elapsed=line(panel,"00:00",26,INK,true,5);
        line(panel,name,25,INK,true,8);
        Training.Set previous=db.previous(name);
        line(panel,previous==null?"No previous set for this exercise.":"Last set: "+setText(previous),14,MUTED,false,4);
        int best=db.best(name);
        if(best>0) line(panel,"Best so far: "+Training.kg(best)+" kg",13,LIME,true,4);
        below(panel,action("+ Log set",true,()->setEntry(s,previous)),12);
        Button back=action("Previous",false,()->{move--;render();});
        Button next=action("Next exercise",false,()->{move++;render();});
        back.setEnabled(move>0);back.setAlpha(move>0?1f:.45f);next.setEnabled(move+1<s.moves.length);next.setAlpha(move+1<s.moves.length?1f:.45f);
        pair(panel,back,next,8);
        LinearLayout rest=card(body,CARD,12);line(rest,"REST TIMER",11,BLUE,true,0);
        timer=line(rest,"01:00",28,INK,true,3);
        pair(rest,action("60s rest",false,()->startTimer(s,60)),action("90s rest",false,()->startTimer(s,90)),8);
        below(rest,action("Reset timer",false,()->{prefs.edit().remove("rest_until").apply();refreshClocks();}),7);
        LinearLayout logged=card(body,CARD,12);line(logged,"SETS • "+name,16,INK,true,0);
        int i=0;
        for(Training.Set set:all) if(set.move==move)line(logged,"Set "+(++i)+"  ·  "+setText(set),14,MUTED,false,7);
        if(i==0)line(logged,"No sets logged for this exercise yet.",14,MUTED,false,6);
        else below(logged,action("Undo last set",false,()->{db.undo(s.id,move);render();}),7);
        pair(body,action("Discard",false,()->new AlertDialog.Builder(this).setTitle("Discard active workout?")
            .setMessage("The sets from this active session will be removed. Previous workouts stay saved.")
            .setNegativeButton("Cancel",null).setPositiveButton("Discard",(d,w)->{db.discard(s.id);clearTimer();move=0;jump(1);}).show()),
            action("Finish workout",true,()->finishWorkout(s)),13);
    }
    private String setText(Training.Set s){return s.reps+" reps × "+(s.grams==0?"bodyweight":Training.kg(s.grams)+" kg");}
    private void setEntry(TrainDb.Session s,Training.Set previous){
        final int selected=move;String name=s.moves[selected];
        LinearLayout l=dialogBox();
        Training.Set recent=previous;
        for(Training.Set set:db.sets(s.id))if(set.move==selected)recent=set;
        EditText reps=field(recent==null?"":""+recent.reps,"e.g. 10",InputType.TYPE_CLASS_NUMBER,3);
        EditText weight=field(recent==null?"0":Training.kg(recent.grams),"0 for bodyweight",InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL,9);
        line(l,"Reps",14,INK,true,5);below(l,reps,2);line(l,"Weight (kg)",14,INK,true,9);below(l,weight,2);
        dialog(name,l,"Save set",d->{
            int n;try{n=Integer.parseInt(reps.getText().toString());if(n<1||n>500)throw new NumberFormatException();}
            catch(NumberFormatException e){reps.setError("Enter 1–500 reps.");return;}
            int g;try{g=Training.grams(weight.getText().toString());if(g<0||g>1000000)throw new IllegalArgumentException();}
            catch(IllegalArgumentException e){weight.setError("Enter 0–1000 kg, with up to 3 decimals.");return;}
            db.addSet(s,new Training.Set(selected,n,g));d.dismiss();startTimer(s,60);render();
        });
    }
    private void finishWorkout(TrainDb.Session s){
        List<Training.Set> sets=db.sets(s.id);
        if(sets.isEmpty()){toast("Log at least one set before finishing.");return;}
        HashSet<Integer> pr=new HashSet<>();
        for(Training.Set set:sets)if(Training.record(set.grams,db.best(s.moves[set.move])))pr.add(set.move);
        db.finish(s.id,System.currentTimeMillis());clearTimer();move=0;jump(2);
        new AlertDialog.Builder(this).setTitle(pr.isEmpty()?"Workout saved":"New personal record!")
            .setMessage(sets.size()+" sets saved"+(pr.isEmpty()?".":". You beat your previous best on "+pr.size()+(pr.size()==1?" exercise.":" exercises.")))
            .setPositiveButton("Done",null).show();
    }
    private void startTimer(TrainDb.Session s,int seconds){
        prefs.edit().putLong("rest_session",s.id).putLong("rest_until",System.currentTimeMillis()+1000L*seconds).apply();
        refreshClocks();
    }
    private void clearTimer(){prefs.edit().remove("rest_session").remove("rest_until").apply();}
    private String clock(long seconds){return String.format(Locale.ROOT,"%02d:%02d",seconds/60,seconds%60);}
    private void refreshClocks(){
        long now=System.currentTimeMillis();
        if(elapsed!=null)elapsed.setText(clock(Math.max(0,(now-activeStart)/1000)));
        if(timer!=null){
            long deadline=prefs.getLong("rest_session",-1)==activeId?prefs.getLong("rest_until",0):0;
            long left=Math.max(0,(deadline-now+999)/1000);
            timer.setText(deadline==0?"Ready":left==0?"Rest complete":clock(left));
        }
    }
    private void progress(List<TrainDb.Session> all){
        head("PROGRESS","See the work","Your completed sessions and best lifts.");
        LocalDate monday=Training.monday(LocalDate.now());int[] week=days(all,monday);int total=Arrays.stream(week).sum();
        LinearLayout trends=card(body,CARD,16);line(trends,"THIS WEEK",11,BLUE,true,0);
        line(trends,total+(total==1?" workout":" workouts"),28,INK,true,5);chart(trends,week);
        LinearLayout prs=card(body,CARD,12);line(prs,"Personal records",21,INK,true,0);
        Map<String,Integer> records=db.records();
        if(records.isEmpty())line(prs,"Your heaviest logged sets show up here after you finish a session.",14,MUTED,false,5);
        for(Map.Entry<String,Integer> r:records.entrySet()){
            String key=r.getKey();
            line(prs,Character.toUpperCase(key.charAt(0))+key.substring(1)+"  ·  "+Training.kg(r.getValue())+" kg",15,LIME,true,8);
        }
        if(!records.isEmpty()) liftTrend(records);
        LinearLayout history=card(body,CARD,12);line(history,"Workout history",21,INK,true,0);
        if(all.isEmpty())line(history,"Your completed sessions appear here.",14,MUTED,false,5);
        for(TrainDb.Session s:all){
            List<Training.Set> sets=db.sets(s.id);
            below(history,action(s.name+"  ·  "+sets.size()+" sets",false,()->detail(s,sets)),8);
            line(history,s.date.format(DATE),12,MUTED,false,3);
        }
        below(body,action("Open classic workout log",false,()->startActivity(new Intent(this,MainActivity.class))),13);
    }
    private void liftTrend(Map<String,Integer> records){
        LinearLayout c=card(body,CARD,12);line(c,"Lift trend",21,INK,true,0);
        line(c,"Heaviest set per session · last 6 sessions",13,MUTED,false,4);
        ArrayList<String> keys=new ArrayList<>(records.keySet()),labels=new ArrayList<>();
        for(String name:keys)labels.add(Character.toUpperCase(name.charAt(0))+name.substring(1));
        Spinner picker=new Spinner(this);
        picker.setContentDescription("Choose exercise for lift trend");
        ArrayAdapter<String> a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,labels);
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);picker.setAdapter(a);
        picker.setMinimumHeight(dp(48));below(c,picker,3);
        LinearLayout chart=vertical();below(c,chart,3);
        picker.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            @Override public void onNothingSelected(AdapterView<?> ignored){}
            @Override public void onItemSelected(AdapterView<?> parent,View v,int index,long id){
                chart.removeAllViews();
                List<TrainDb.Lift> points=db.liftTrend(keys.get(index));
                int max=1;for(TrainDb.Lift point:points) max=Math.max(max,point.grams);
                DateTimeFormatter date=DateTimeFormatter.ofPattern("d MMM",Locale.ENGLISH);
                for(TrainDb.Lift pt:points){
                    line(chart,LocalDate.parse(pt.day).format(date)+"  ·  "+Training.kg(pt.grams)+" kg",13,INK,true,5);
                    FrameLayout ruler=new FrameLayout(ProActivity.this);
                    ruler.setBackground(box(CHIP,4,0));
                    View fill=new View(ProActivity.this);fill.setBackground(box(BLUE,4,0));
                    ruler.addView(fill,new FrameLayout.LayoutParams(1,-1));
                    final int peak=max;
                    ruler.addOnLayoutChangeListener((view,x,y,u,w,oldX,oldY,oldU,oldW)->{
                        int width=Math.max(dp(4),Math.round((u-x)*((float)pt.grams/peak)));
                        if(fill.getLayoutParams().width!=width){fill.getLayoutParams().width=width;fill.requestLayout();}
                    });
                    LinearLayout.LayoutParams q=new LinearLayout.LayoutParams(-1,dp(6));q.topMargin=dp(3);chart.addView(ruler,q);
                }
            }
        });
    }
    private void detail(TrainDb.Session s,List<Training.Set> sets){
        LinearLayout l=dialogBox();line(l,s.date.format(DATE)+" • "+sets.size()+" sets",14,MUTED,false,3);
        long vol=0;for(Training.Set set:sets)vol+=set.volume();
        line(l,"Weighted volume: "+Training.kg(vol)+" kg",15,BLUE,true,7);
        for(int i=0;i<s.moves.length;i++){
            final int m=i;
            if(sets.stream().noneMatch(x->x.move==m))continue;
            line(l,s.moves[i],16,INK,true,10);
            for(Training.Set x:sets)if(x.move==i)line(l,setText(x),14,MUTED,false,4);
        }
        ScrollView sc=new ScrollView(this);sc.addView(l);
        new AlertDialog.Builder(this).setTitle(s.name).setView(sc).setPositiveButton("Done",null).show();
    }
    private void chart(LinearLayout parent,int[] values){
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.BOTTOM);
        int max=Math.max(1,Arrays.stream(values).max().orElse(1));String[] names={"M","T","W","T","F","S","S"};
        for(int i=0;i<values.length;i++){
            LinearLayout col=vertical();col.setGravity(Gravity.CENTER_HORIZONTAL|Gravity.BOTTOM);
            TextView n=text(""+values[i],11,MUTED,true);n.setGravity(Gravity.CENTER);below(col,n,0);
            View b=new View(this);b.setBackground(box(values[i]==0?STROKE:BLUE,5,0));
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(17),dp(Math.max(4,57f*values[i]/max)));p.topMargin=dp(4);col.addView(b,p);
            TextView t=text(names[i],11,MUTED,false);t.setGravity(Gravity.CENTER);below(col,t,5);
            col.setContentDescription(java.time.DayOfWeek.of(i+1).toString()+": "+values[i]+" workouts");
            row.addView(col,new LinearLayout.LayoutParams(0,-2,1));
        }
        below(parent,row,12);
    }
    private void coach(List<TrainDb.Session> all){
        head("AI COACH","Replay your week","Private, on-device feedback. No API key.");
        LinearLayout c=card(body,0xff202f57,16);line(c,"CONSISTENCY",11,BLUE,true,0);
        if(all.isEmpty())line(c,"Finish your first live workout to unlock insights.",20,INK,true,5);
        else{
            LocalDate mon=Training.monday(LocalDate.now());
            int current=Arrays.stream(days(all,mon)).sum(),prev=Arrays.stream(days(all,mon.minusDays(7))).sum();
            line(c,current+" this week · "+prev+" last week",22,INK,true,5);
            line(c,"Based on completed workouts. This week is still in progress.",14,MUTED,false,6);
        }
        ArrayList<Workout> recent=new ArrayList<>();
        for(TrainDb.Session s:all){int minutes=(int)Math.min(600,Math.max(1,(s.end-s.start+30000)/60000));
            recent.add(new Workout(0,s.date,s.name,"Strength",minutes,3,""));}
        Coach.Estimate model=Coach.estimate(recent,LocalDate.now());
        LinearLayout trend=card(body,CARD,12);line(trend,"Training duration",21,INK,true,0);
        if(model.ready()){
            line(trend,model.trend+" · about "+model.minutes+" min",20,BLUE,true,7);
            line(trend,"Estimate based on "+model.samples+" active days in the last 28 days. It describes your pattern, not a target.",14,MUTED,false,6);
        } else {
            line(trend,"Learning your pattern",18,BLUE,true,7);
            line(trend,model.samples+" of 4 recent training days logged. The estimate appears after 4 different workout days.",14,MUTED,false,6);
        }
        LinearLayout privacy=card(body,CARD,12);line(privacy,"What the coach uses",18,INK,true,0);
        line(privacy,"Session counts and a small linear regression model for duration. It does not send workout data anywhere or provide medical advice.",14,MUTED,false,6);
    }
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
}
