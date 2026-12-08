package com.dhruvpatel.aifitnesstracker;
import java.time.LocalDate;
final class TrainingTest {
 public static void main(String[] args) {
  check(Training.grams("12.5")==12500);
  check(Training.grams("12,125")==12125);
  check(Training.kg(12500).equals("12.5"));
  check(Training.kg(0).equals("0"));
  check(new Training.Set(0,10,25000).volume()==250000L);
  check(new Training.Set(0,500,1000000).volume()==500000000L);
  check(Training.key("  BENCH   Press ").equals("bench press"));
  check(Training.record(20000,19000) && !Training.record(19000,19000) && !Training.record(19000,0));
  LocalDate mon=Training.monday(LocalDate.of(2026,12,13));
  check(mon.equals(LocalDate.of(2026,12,7)));
  check(Training.weekIndex(mon.plusDays(6),mon)==6 && Training.weekIndex(mon.plusDays(7),mon)==-1 && Training.weekIndex(mon.minusDays(1),mon)==-1);
  rejects(()->new Training.Set(0,0,0));rejects(()->new Training.Set(-1,10,0));
  rejects(()->new Training.Set(0,10,-10));rejects(()->Training.grams("12.1111"));
  System.out.println("PASS: 14 training tests (weight, volume, date windows and PR rules).");
 }
 static void check(boolean yes){if(!yes)throw new AssertionError();}
 static void rejects(Runnable r){try{r.run();}catch(IllegalArgumentException e){return;}throw new AssertionError("Accepted invalid input");}
}
