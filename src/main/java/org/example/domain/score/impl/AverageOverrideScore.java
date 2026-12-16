package org.example.domain.score.impl;

import org.example.domain.score.Score;

public class AverageOverrideScore implements Score<Double> {

    private double sum;
    private int count;

    public AverageOverrideScore() {
        setupDefault();
    }

    @Override
    public void updateScore(Double value) {
        sum += value;
        count++;
    }

    @Override
    public void setupDefault() {
    }

    @Override
    public Double getResult() {
        return sum / count;
    }
}
