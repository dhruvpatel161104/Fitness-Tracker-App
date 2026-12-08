package com.dhruvpatel.aifitnesstracker;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

final class Training {
    static final class Set {
        final int move, reps, grams;
        Set(int move,int reps,int grams) {
            if(move<0 || reps<1 || reps>500 || grams<0 || grams>1000000)
                throw new IllegalArgumentException("Check reps and weight.");
            this.move=move; this.reps=reps; this.grams=grams;
        }
        long volume(){return (long) reps*grams;}
    }
    static int grams(String kg) {
        try { return new BigDecimal(kg.trim().replace(',','.')).movePointRight(3).intValueExact(); }
        catch(ArithmeticException|NumberFormatException e) { throw new IllegalArgumentException("Use a weight such as 12.5 kg."); }
    }
    static String kg(long grams) { return BigDecimal.valueOf(grams,3).stripTrailingZeros().toPlainString(); }
    static int weekIndex(LocalDate date, LocalDate monday) {
        long days=date.toEpochDay()-monday.toEpochDay();return days>=0&&days<7?(int)days:-1;
    }
    static LocalDate monday(LocalDate day){return day.minusDays(day.getDayOfWeek().getValue()-1);}
    static String key(String s){return s.trim().replaceAll("\\s+"," ").toLowerCase(Locale.ROOT);}
    static boolean record(int grams,int previous) {return previous>0 && grams>previous;}
}
