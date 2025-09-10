package com.elderhealth.guardian.data.model;

public class SensorData {
    private double temp;
    private double HR;
    private String spo2;

    // Getters 和 Setters
    public double getTemp() {
        return temp;
    }

    public void setTemp(double temp) {
        this.temp = temp;
    }

    public double getHR() {
        return HR;
    }

    public void setHR(double HR) {
        this.HR = HR;
    }

    public String getSpo2() {
        return spo2;
    }

    public void setSpo2(String spo2) {
        this.spo2 = spo2;
    }

    @Override
    public String toString() {
        return "SensorData{" +
                "temp=" + temp +
                ", HR=" + HR +
                ", spo2='" + spo2 + '\'' +
                '}';
    }
}