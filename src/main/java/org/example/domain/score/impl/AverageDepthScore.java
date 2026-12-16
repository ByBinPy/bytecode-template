package org.example.domain.score.impl;

import org.example.domain.score.Score;

public class AverageDepthScore implements Score<Double> {

    private double value;
    private double count;

    @Override
    public void updateScore(Double value) {
        count++;
        this.value += value;
    }

    @Override
    public void setupDefault() {
        this.value = 0.0;
    }

    @Override
    public Double getResult() {
        return value / count;
    }
}
