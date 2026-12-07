package com.expowave.util;

import java.text.DecimalFormat;
import java.util.ArrayDeque;

public class SMAfloatVariable {

    private float currSum;
    private int windowSize;
    private float firstMeasurement;
    private ArrayDeque<Float> measurements;
    DecimalFormat df = new DecimalFormat("####.###");

    public SMAfloatVariable(int windowSize) {
        this.measurements = new ArrayDeque<Float>(windowSize);
        this.windowSize = windowSize;
    }

    public void addMeasurement(float measurement) {
        currSum += measurement;
        measurements.add(measurement);
        if (measurements.size() > windowSize) {
            firstMeasurement = measurements.poll();
            currSum = currSum - firstMeasurement;
        }
    }

    public void clear() {
        this.measurements.clear();
        this.currSum = 0;
    }

    public double getMean() {
        if (measurements.isEmpty()) {
            return 0;
        } else {
            return (double) currSum / measurements.size();
        }
    }

    public float getSum() {
        return (float) currSum;
    }

    public int getSize() {
        return this.measurements.size();
    }

    public String toString() {
        return df.format(this.getMean());
    }
}
