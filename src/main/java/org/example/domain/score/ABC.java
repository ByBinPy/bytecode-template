package org.example.domain.score;

public record ABC(int assignmentsCount, int branchesCount, int conditionsCount) {
    public double getMetric() {
        return Math.sqrt((double) assignmentsCount * assignmentsCount
                + (double) branchesCount * branchesCount
                + (double) conditionsCount * conditionsCount);
    }
}
