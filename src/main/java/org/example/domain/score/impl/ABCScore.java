package org.example.domain.score.impl;

import org.example.domain.score.ABC;
import org.example.domain.score.Score;

public class ABCScore implements Score<ABC> {

    private int assignments;
    private int branches;
    private int conditions;

    public ABCScore() {
        setupDefault();
    }

    @Override
    public void updateScore(ABC value) {
        assignments += value.assignmentsCount();
        branches += value.branchesCount();
        conditions += value.conditionsCount();
    }

    @Override
    public void setupDefault() {
        assignments = 0;
        branches = 0;
        conditions = 0;
    }

    @Override
    public ABC getResult() {
        return new ABC(assignments, branches, conditions);
    }
}
