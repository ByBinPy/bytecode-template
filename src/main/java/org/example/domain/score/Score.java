package org.example.domain.score;

public interface Score<T> {
    void updateScore(T value);

    void setupDefault();

    T getResult();
}
