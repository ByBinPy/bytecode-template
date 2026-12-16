package org.example.domain.score.impl;

import org.example.domain.score.Score;

public class MaxDepthScore implements Score<Integer> {

    private int value;

    public MaxDepthScore() {
        setupDefault();
    }

    @Override
    public void updateScore(Integer value) {
        this.value = Math.max(value, this.value);
    }

    @Override
    public void setupDefault() {
        value = 0;
    }

    @Override
    public Integer getResult() {
        return value;
    }
}
