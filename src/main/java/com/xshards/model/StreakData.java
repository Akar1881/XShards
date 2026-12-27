package com.xshards.model;

import java.time.LocalDate;

public class StreakData {
    private LocalDate lastLoginDate;
    private int streakDays;
    private double multiplier;
    private String stage;

    public StreakData(LocalDate lastLoginDate, int streakDays, double multiplier, String stage) {
        this.lastLoginDate = lastLoginDate;
        this.streakDays = streakDays;
        this.multiplier = multiplier;
        this.stage = stage;
    }

    public LocalDate getLastLoginDate() {
        return lastLoginDate;
    }

    public void setLastLoginDate(LocalDate lastLoginDate) {
        this.lastLoginDate = lastLoginDate;
    }

    public int getStreakDays() {
        return streakDays;
    }

    public void setStreakDays(int streakDays) {
        this.streakDays = streakDays;
    }

    public double getMultiplier() {
        return multiplier;
    }

    public void setMultiplier(double multiplier) {
        this.multiplier = multiplier;
    }

    public String getStage() {
        return stage;
    }

    public void setStage(String stage) {
        this.stage = stage;
    }
}
