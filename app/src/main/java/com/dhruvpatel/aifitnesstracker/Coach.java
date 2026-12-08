package com.dhruvpatel.aifitnesstracker;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

final class Coach {
    private Coach() {}
    static int[] minutesByDay(List<Workout> workouts, LocalDate today, int days) {
        int[] totals = new int[days];
        for (Workout w : workouts) {
            long offset = ChronoUnit.DAYS.between(w.date, today);
            if (offset >= 0 && offset < days) totals[days - 1 - (int) offset] += w.minutes;
        }
        return totals;
    }
    static int count(List<Workout> workouts, LocalDate today, int days) {
        int count = 0;
        for (Workout w : workouts) {
            long offset = ChronoUnit.DAYS.between(w.date,today);
            if(offset >= 0 && offset < days) count++;
        }
        return count;
    }
    static final class Estimate {
        final int minutes, samples;
        final String trend;
        Estimate(int minutes,int samples,String trend) {
            this.minutes=minutes; this.samples=samples; this.trend=trend;
        }
        boolean ready() { return samples >= 4; }
    }
    // Fits minutes vs. workout-day index over recent logged days, not days with no workout.
    // Predicts a pattern, not a training prescription.
    static Estimate estimate(List<Workout> workouts, LocalDate today) {
        Map<LocalDate,Integer> daily = new TreeMap<>();
        for (Workout w : workouts) {
            long days = ChronoUnit.DAYS.between(w.date,today);
            if(days >= 0 && days < 28) daily.merge(w.date,w.minutes,Integer::sum);
        }
        int n=daily.size();
        if(n<4) return new Estimate(0,n,"Not enough data");
        double sx=0, sy=0, sxx=0, sxy=0;
        int i=0, lo=Integer.MAX_VALUE, hi=0;
        for (int y : daily.values()) {
            sx+=i; sy+=y; sxx+=(double)i*i; sxy+=(double)i*y; i++;
            lo=Math.min(lo,y); hi=Math.max(hi,y);
        }
        double slope=(n*sxy-sx*sy)/(n*sxx-sx*sx);
        double prediction=(sy-slope*sx)/n + slope*n;
        int bounded=(int)Math.round(Math.min(hi,Math.max(lo,prediction)));
        String trend=slope>1.5 ? "Getting longer" : slope< -1.5 ? "Getting shorter" : "Holding steady";
        return new Estimate(bounded,n,trend);
    }
}
