package com.dhruvpatel.aifitnesstracker;

import java.time.LocalDate;

final class Workout {
    final long id;
    final LocalDate date;
    final String name, type, notes;
    final int minutes, effort;
    Workout(long id, LocalDate date, String name, String type, int minutes, int effort, String notes) {
        if (date == null || name == null || name.trim().isEmpty() || name.trim().length() > 60
                || type == null || type.isEmpty() || minutes < 1 || minutes > 600
                || effort < 1 || effort > 5 || notes == null || notes.length() > 240) {
            throw new IllegalArgumentException("Check the workout details.");
        }
        this.id=id; this.date=date; this.name=name.trim(); this.type=type;
        this.minutes=minutes; this.effort=effort; this.notes=notes;
    }
}
