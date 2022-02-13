package com.example.sensorlogger;

import android.hardware.Sensor;
import android.hardware.SensorDirectChannel;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.MemoryFile;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AppCompatActivity;

import com.opencsv.CSVWriter;
import com.opencsv.bean.StatefulBeanToCsv;
import com.opencsv.bean.StatefulBeanToCsvBuilder;
import com.opencsv.exceptions.CsvDataTypeMismatchException;
import com.opencsv.exceptions.CsvRequiredFieldEmptyException;

import java.io.File;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private Boolean recording =false;
    private SensorManager sensorManager;
    private Sensor accelerometerSensor;
    private Sensor gyroSensor;
    private Sensor magSensor;
    private SensorEventListener accListener;
    private SensorEventListener gyroListener;
    private SensorEventListener magListener;
    private CSVWriter accWriter;
    private CSVWriter gyroWriter;
    private CSVWriter magWriter;
    private List<SensorVector> accList;
    private List<SensorVector> gyroList;
    private List<SensorVector> magList;





    @RequiresApi(api = Build.VERSION_CODES.O)
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        /*
           UI components
         */
        Button button = (Button) findViewById(R.id.start_btn);
        TextView timerView = (TextView) findViewById(R.id.timer_view);
        TextView accView = (TextView) findViewById(R.id.acc_view);
        TextView gyroView = (TextView) findViewById(R.id.gyro_view);
        TextView magView = (TextView) findViewById(R.id.mag_view);

        CountDownTimer countDown = new CountDownTimer(30000, 1000) {

            public void onTick(long millisUntilFinished) {
                timerView.setText(String.valueOf(millisUntilFinished/1000));
            }

            public void onFinish() {
                playAlarm();
                timerView.setText("30");
                button.setText("Start");
                stopRecording();
                //Writing to csv files
                StatefulBeanToCsv accBeans = new StatefulBeanToCsvBuilder(accWriter).build();
                StatefulBeanToCsv gyroBeans = new StatefulBeanToCsvBuilder(gyroWriter).build();
                StatefulBeanToCsv magBeans = new StatefulBeanToCsvBuilder(magWriter).build();
                try {
                    accBeans.write(accList);
                    accWriter.close();
                    gyroBeans.write(gyroList);
                    gyroWriter.close();
                    magBeans.write(magList);
                    magWriter.close();
                } catch (CsvDataTypeMismatchException e) {
                    e.printStackTrace();
                } catch (CsvRequiredFieldEmptyException e) {
                    e.printStackTrace();
                } catch (IOException e) {
                    e.printStackTrace();
                }
                Toast.makeText(MainActivity.this,"Data has been recorded",Toast.LENGTH_LONG).show();
            }
        };
        button.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if(recording){
                    button.setText("Start");
                    stopRecording();
                    countDown.cancel();
                    timerView.setText("30");
                    //Removing incomplete data
                    refreshFiles();
                }else{
                    //Renewing the files
                    initializeFiles();
                    button.setText("Cancel");
                    startRecording();
                    countDown.start();
                }
            }
        });

        /*
           Declaring sensors
         */
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        accelerometerSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER_UNCALIBRATED);
        gyroSensor = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE_UNCALIBRATED);
        magSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD_UNCALIBRATED);
        /*
            Declaring lists as buffers
         */
        accList = new ArrayList<>();
        gyroList = new ArrayList<>();
        magList = new ArrayList<>();

        /*  Declaring listeners
            Ideal sample rate = 100Hz
         */
        accListener = new SensorEventListener() {
            @Override
            public void onSensorChanged(SensorEvent sensorEvent) {
                accView.setText("("+sensorEvent.values[0] +","+sensorEvent.values[1]+","+sensorEvent.values[2]+")");
                if(recording)
                    accList.add(new SensorVector(
                            String.valueOf(sensorEvent.values[0]),
                            String.valueOf(sensorEvent.values[1]),
                            String.valueOf(sensorEvent.values[2]),
                            String.valueOf(sensorEvent.timestamp)
                    ));

            }

            @Override
            public void onAccuracyChanged(Sensor sensor, int i) {

            }
        };

        gyroListener = (new SensorEventListener() {
            @Override
            public void onSensorChanged(SensorEvent sensorEvent) {
                gyroView.setText("("+sensorEvent.values[0] +","+sensorEvent.values[1]+","+sensorEvent.values[2]+")");
                if(recording)
                    gyroList.add(new SensorVector(
                            String.valueOf(sensorEvent.values[0]),
                            String.valueOf(sensorEvent.values[1]),
                            String.valueOf(sensorEvent.values[2]),
                            String.valueOf(sensorEvent.timestamp)
                    ));
            }

            @Override
            public void onAccuracyChanged(Sensor sensor, int i) {
            }
        });

        magListener = new SensorEventListener() {
            @Override
            public void onSensorChanged(SensorEvent sensorEvent) {
                magView.setText("("+sensorEvent.values[0] +","+sensorEvent.values[1]+","+sensorEvent.values[2]+")");
                if(recording)
                    magList.add(new SensorVector(
                            String.valueOf(sensorEvent.values[0]),
                            String.valueOf(sensorEvent.values[1]),
                            String.valueOf(sensorEvent.values[2]),
                            String.valueOf(sensorEvent.timestamp)
                    ));
            }
            @Override
            public void onAccuracyChanged(Sensor sensor, int i) {

            }
        };
         /*
            For accelerometer and gyroscope the 10000 microseconds provides 100hz sample rate
         */
         sensorManager.registerListener(accListener,accelerometerSensor,10080);
         sensorManager.registerListener(gyroListener,gyroSensor,10080);
         /*For magnetometer the lowest latency possible provides 100hz sample rate
          All values are in micro-Tesla (uT) and are reported in the fields of
          source: https://source.android.com/devices/sensors/sensor-types
         */
         sensorManager.registerListener(magListener,magSensor,0);
    }

    public void  refreshFiles(){
        try {
            //Writers
            accWriter.close();
            gyroWriter.close();
            magWriter.close();
            //File
            new File("acc_data.csv").delete();
            new File("gyro_data.csv").delete();
            new File("mag_data.csv").delete();
            clearLists();
        } catch (IOException error) {
            error.printStackTrace();
            Toast.makeText(MainActivity.this,error.toString(),Toast.LENGTH_LONG).show();
        }

    }

    public void  initializeFiles(){
        try {
            //File removal
            new File("acc_data.csv").delete();
            new File("gyro_data.csv").delete();
            new File("mag_data.csv").delete();
            accWriter = new CSVWriter( new OutputStreamWriter(openFileOutput("acc_data.csv",MODE_PRIVATE)));
            gyroWriter = new CSVWriter( new OutputStreamWriter(openFileOutput("gyro_data.csv",MODE_PRIVATE)));
            magWriter = new CSVWriter( new OutputStreamWriter( openFileOutput("mag_data.csv",MODE_PRIVATE)));
            clearLists();
        } catch (IOException error) {
            error.printStackTrace();
            Toast.makeText(MainActivity.this,error.toString(),Toast.LENGTH_LONG).show();
        }
    }

    public void playAlarm(){
        try {
            Uri notification = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            Ringtone r = RingtoneManager.getRingtone(getApplicationContext(), notification);
            r.play();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void startRecording(){
        recording = true;
    }

    public void stopRecording(){
        recording = false;
    }

    public void clearLists(){
        accList.clear();
        gyroList.clear();
        magList.clear();
    }
    public void unregisterListeners(){
        sensorManager.unregisterListener(accListener,accelerometerSensor);
        sensorManager.unregisterListener(gyroListener,gyroSensor);
        sensorManager.unregisterListener(magListener,magSensor);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        unregisterListeners();
    }
}
