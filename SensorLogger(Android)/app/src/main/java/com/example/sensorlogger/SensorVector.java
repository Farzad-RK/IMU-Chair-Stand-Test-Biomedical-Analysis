package com.example.sensorlogger;

import com.opencsv.bean.CsvBindByPosition;

public class SensorVector {

    @CsvBindByPosition(position = 0)
    private String x;
    @CsvBindByPosition(position = 1)
    private String y;
    @CsvBindByPosition(position = 2)
    private String z;
    @CsvBindByPosition(position = 3)
    private String timestamp;

    public SensorVector(String x ,String y, String z,String timestamp){
        this.x = x;
        this.y= y;
        this.z = z;
        this.timestamp = timestamp;
    }
}
