package org.example.domain.score.impl;

import org.example.domain.score.Score;

public class AverageFieldScore implements Score<Double> {

    private double fieldCount;
    private int classCount;

    @Override
    public void updateScore(Double value) {
        fieldCount += value;
        classCount++;
    }

    @Override
    public void setupDefault() {
        fieldCount = 0;
        classCount = 0;
    }

    @Override
    public Double getResult() {
        return fieldCount / classCount;
    }
}
