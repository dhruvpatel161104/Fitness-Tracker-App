package com.dhruvpatel.aifitnesstracker;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class CoachTest {
    private static final LocalDate TODAY=LocalDate.of(2026,12,7);
    private static Workout log(int days,int minutes) {
        return new Workout(0,TODAY.minusDays(days),"Test","Cardio",minutes,3,"");
    }
    private static void check(boolean passed,String description) {
        if(!passed) throw new AssertionError(description);
    }
    public static void main(String[] args) {
        check(!Coach.estimate(List.of(),TODAY).ready(),"Empty coach stays idle");
        List<Workout> split=List.of(log(6,10),log(6,5),log(0,20),log(7,30),log(-1,5));
        check(Arrays.equals(Coach.minutesByDay(split,TODAY,7),new int[]{15,0,0,0,0,0,20}),"Daily totals and boundaries");
        check(Coach.count(split,TODAY,7)==3,"Recent count excludes older or future records");
        check(Coach.estimate(List.of(log(0,5),log(0,10),log(0,15),log(0,20)),TODAY).samples==1,"Same day rows count once");
        Coach.Estimate rising=Coach.estimate(List.of(log(4,20),log(3,25),log(2,30),log(0,35),log(28,200)),TODAY);
        check(rising.ready() && rising.samples==4 && rising.minutes==35 && rising.trend.equals("Getting longer"),"Rising estimate is capped and old values excluded");
        Coach.Estimate falling=Coach.estimate(List.of(log(4,35),log(3,30),log(2,25),log(0,20)),TODAY);
        check(falling.minutes==20 && falling.trend.equals("Getting shorter"),"Falling estimate stays within observed range");
        List<Workout> constant=new ArrayList<>();
        for(int i=0;i<28;i++) constant.add(log(i,25));
        Coach.Estimate stable=Coach.estimate(constant,TODAY);
        check(stable.samples==28 && stable.minutes==25 && stable.trend.equals("Holding steady"),"Constant pattern stays stable");
        check(!Coach.estimate(List.of(log(0,30),log(1,30),log(2,30),log(-1,30)),TODAY).ready(),"Future workouts do not count");
        try {log(0,-1);throw new AssertionError("Accepted invalid duration");} catch(IllegalArgumentException expected) {}
        check(new Workout(0,TODAY,"   Swim   ","Cardio",25,3,"").name.equals("Swim"),"Normalizes name");
        System.out.println("PASS: 10 checks (range validation, weekly totals, recent log count and offline coach).");
    }
}
