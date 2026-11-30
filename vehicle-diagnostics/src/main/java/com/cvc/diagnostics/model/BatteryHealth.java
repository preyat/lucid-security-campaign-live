package com.cvc.diagnostics.model;

public class BatteryHealth {

    private double stateOfChargePct;
    private double stateOfHealthPct;
    private double packVoltage;
    private double cellTempMaxC;
    private double cellTempMinC;

    public double getStateOfChargePct() {
        return stateOfChargePct;
    }

    public void setStateOfChargePct(double stateOfChargePct) {
        this.stateOfChargePct = stateOfChargePct;
    }

    public double getStateOfHealthPct() {
        return stateOfHealthPct;
    }

    public void setStateOfHealthPct(double stateOfHealthPct) {
        this.stateOfHealthPct = stateOfHealthPct;
    }

    public double getPackVoltage() {
        return packVoltage;
    }

    public void setPackVoltage(double packVoltage) {
        this.packVoltage = packVoltage;
    }

    public double getCellTempMaxC() {
        return cellTempMaxC;
    }

    public void setCellTempMaxC(double cellTempMaxC) {
        this.cellTempMaxC = cellTempMaxC;
    }

    public double getCellTempMinC() {
        return cellTempMinC;
    }

    public void setCellTempMinC(double cellTempMinC) {
        this.cellTempMinC = cellTempMinC;
    }
}
