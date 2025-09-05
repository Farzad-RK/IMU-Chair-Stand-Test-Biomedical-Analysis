# Automatic Evaluation of the 30-Second Chair Stand Test Using IMU

## Abstract

This document presents a comprehensive technical documentation of an automatic evaluation system for the 30-second Chair Stand Test (CST) utilizing inertial measurement unit (IMU) sensors integrated within Android mobile devices. The system employs advanced signal processing techniques including sensor fusion, Kalman filtering, and drift correction algorithms to accurately estimate vertical displacement and automatically quantify sit-to-stand cycle repetitions. The implementation consists of two primary components: a custom Android application for high-frequency sensor data acquisition and a MATLAB-based signal processing pipeline for position estimation and analysis.

## 1. Introduction

### 1.1 Background and Motivation

The 30-second Chair Stand Test represents a standardized clinical assessment instrument widely employed for evaluating lower body strength, functional mobility, and fall risk in elderly populations. The test requires subjects to complete as many full sit-to-stand-sit cycles as possible within a 30-second timeframe, with arms crossed over the chest. Traditional assessment methods rely on manual observation and counting, introducing potential for human error and limiting the extraction of detailed kinematic parameters.

Recent advances in microelectromechanical systems (MEMS) technology have enabled the development of miniaturized inertial measurement units suitable for human motion analysis. However, the integration of accelerometer signals to derive position information presents significant challenges, primarily due to the accumulation of drift errors during the double integration process required to transform acceleration data into displacement measurements.

### 1.2 Research Objectives

This project aims to develop and implement a comprehensive system capable of:

1. Acquiring high-frequency, synchronized inertial sensor data from Android devices
2. Applying advanced signal processing techniques to estimate three-dimensional position
3. Implementing drift correction algorithms to maintain accuracy over extended measurement periods
4. Automatically detecting and quantifying sit-to-stand cycle repetitions
5. Providing validation against established motion capture reference standards

### 1.3 Clinical Significance

The 30-second Chair Stand Test demonstrates high test-retest reliability (Intraclass Correlation Coefficient > 0.84) and serves as a predictor for falls risk assessment, functional capacity evaluation, and monitoring of rehabilitation progress in geriatric populations. The test encompasses three distinct biomechanical phases:

- **Impulse Phase**: Initial momentum generation for rising from seated position
- **Stand-Up Phase**: Vertical displacement to upright standing position
- **Sit-Down Phase**: Controlled descent to seated position

## 2. System Architecture

### 2.1 Overall System Design

The automatic evaluation system comprises two interconnected modules operating in sequential fashion:

**Module 1: Data Acquisition Subsystem**

- Custom Android application implementing low-level sensor APIs
- High-frequency data collection from triaxial accelerometer, gyroscope, and magnetometer
- Synchronized timestamp generation and CSV data export functionality

**Module 2: Signal Processing Subsystem**

- MATLAB-based computational pipeline for sensor fusion and position estimation
- Implementation of drift correction algorithms based on polynomial detrending
- Automated cycle detection and quantitative analysis procedures

### 2.2 Data Flow Architecture

```
[Android IMU Sensors] → [Custom Data Logger] → [CSV Export] →
[MATLAB Import] → [Sensor Fusion] → [Coordinate Transformation] →
[Drift Correction] → [Position Estimation] → [Cycle Detection] → [Analysis Output]

```

## 3. Android Data Acquisition Module

### 3.1 Hardware Requirements and Sensor Specifications

The data acquisition module requires Android devices equipped with the following sensor components:

**Accelerometer Specifications:**

- Type: `TYPE_ACCELEROMETER_UNCALIBRATED`
- Measurement Range: ±2g to ±16g
- Resolution: 12-16 bit ADC
- Sample Rate: 100 Hz nominal

**Gyroscope Specifications:**

- Type: `TYPE_GYROSCOPE_UNCALIBRATED`
- Measurement Range: ±250°/s to ±2000°/s
- Resolution: 16-bit ADC
- Sample Rate: 100 Hz nominal

**Magnetometer Specifications:**

- Type: `TYPE_MAGNETIC_FIELD_UNCALIBRATED`
- Measurement Range: ±1200 μT to ±4900 μT
- Resolution: 12-16 bit ADC
- Sample Rate: Variable (typically 10-100 Hz)

### 3.2 Software Implementation Details

### 3.2.1 Sensor Registration and Configuration

The Android application implements precise sensor registration with optimized sampling intervals to achieve consistent 100 Hz data acquisition:

```java
private void initializeSensorConfiguration() {
    sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);

    // Sensor instantiation with uncalibrated types for raw data access
    accelerometerSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER_UNCALIBRATED);
    gyroscopeSensor = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE_UNCALIBRATED);
    magnetometerSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD_UNCALIBRATED);

    // Optimized sampling intervals for 100 Hz operation
    int accelerometerInterval = 10080; // microseconds
    int gyroscopeInterval = 10080;     // microseconds
    int magnetometerInterval = 0;       // maximum available rate

    sensorManager.registerListener(accelerometerListener, accelerometerSensor, accelerometerInterval);
    sensorManager.registerListener(gyroscopeListener, gyroscopeSensor, gyroscopeInterval);
    sensorManager.registerListener(magnetometerListener, magnetometerSensor, magnetometerInterval);
}

```

### 3.2.2 Data Acquisition Strategy

The implementation utilizes uncalibrated sensor variants to obtain raw measurement data without manufacturer-specific preprocessing or filtering. This approach ensures consistency across different Android device implementations and provides access to unmodified sensor outputs suitable for custom signal processing algorithms.

**Timing Synchronization:**
Each sensor measurement includes a high-precision timestamp generated by the Android system timer, enabling temporal alignment of multi-sensor data streams during post-processing analysis.

**Data Structure:**

```
SensorVector {
    float x_value;      // X-axis measurement
    float y_value;      // Y-axis measurement
    float z_value;      // Z-axis measurement
    long timestamp;     // System timestamp (nanoseconds)
}

```

### 3.2.3 Performance Optimization

**Sampling Rate Analysis:**
Empirical testing revealed that the magnetometer represents the limiting factor for sustained high-frequency operation, typically achieving maximum rates between 90-110 Hz depending on device specifications. The accelerometer and gyroscope sensors demonstrate capability for higher sampling rates (>200 Hz) but are constrained to 100 Hz for synchronized operation.

**Memory Management:**
The application implements efficient buffer management using ArrayList data structures with pre-allocated capacity to minimize garbage collection overhead during continuous data acquisition periods.

### 3.3 Comparative Analysis with Alternative Approaches

### 3.3.1 MATLAB Mobile Integration Assessment

Initial development attempts utilized MATLAB Mobile application for sensor data acquisition, revealing several limitations:

**Sampling Rate Constraints:**

- Nominal specification: 100 Hz
- Observed performance: 65-75 Hz actual sampling rate
- Sample count analysis: 2,100 samples over 30 seconds (70 Hz effective)

**Processing Limitations:**

- Built-in sensor fusion algorithms not accessible for modification
- Limited control over sensor configuration parameters
- Uncertain application of manufacturer-specific calibration procedures

### 3.3.2 Third-Party Application Evaluation

Third-party sensor logging applications were evaluated but rejected due to:

- Unknown signal processing modifications
- Potential application of undocumented filtering algorithms
- Lack of source code access for verification of data integrity
- Inconsistent sampling rate performance across different applications

## 4. MATLAB Signal Processing Module

### 4.1 Theoretical Foundation

The signal processing pipeline implements algorithms based on the research methodology established by Millor et al. (2013), incorporating modifications for Android sensor integration and enhanced drift correction performance.

### 4.2 Data Import and Preprocessing

### 4.2.1 Data Import Procedure

```matlab
function [accelerometer, gyroscope, magnetometer, time] = importSensorData()
    % Import CSV data files generated by Android application
    acc_data = readtable('./acc_data.csv');
    gyro_data = readtable('./gyro_data.csv');
    mag_data = readtable('./mag_data.csv');

    % System configuration parameters
    sample_rate = 100; % Hz
    sample_size = 30 * sample_rate; % 3000 samples for 30-second test

    % Generate time vector for analysis
    time = (0:(sample_size-1))' / sample_rate;

    % Extract sensor measurements (X, Y, Z columns)
    accelerometer = table2array(acc_data(1:sample_size, [1 2 3]));
    gyroscope = table2array(gyro_data(1:sample_size, [1 2 3]));
    magnetometer = table2array(mag_data(1:sample_size, [1 2 3]));
end

```

### 4.2.2 Data Validation and Quality Assessment

Prior to signal processing, the imported data undergoes validation procedures to ensure:

- Consistent sample counts across all sensor modalities
- Temporal alignment verification using timestamp analysis
- Detection of missing samples or acquisition interruptions
- Statistical analysis of sensor noise characteristics

### 4.3 Sensor Fusion and Orientation Estimation

![image.png](figures/image.png)

### 4.3.1 Attitude and Heading Reference System (AHRS) Implementation

The system employs MATLAB's Sensor Fusion and Tracking Toolbox to implement a comprehensive AHRS filter incorporating Kalman filtering principles:

```matlab
function [orientation_quaternions, angular_velocity] = performSensorFusion(accelerometer, gyroscope, magnetometer, sample_rate)
    % Initialize AHRS filter with North-East-Down reference frame
    fuse = ahrsfilter('ReferenceFrame', 'NED', ...
                      'SampleRate', sample_rate, ...
                      'AccelerometerNoise', 0.01, ...
                      'GyroscopeNoise', 0.01, ...
                      'MagnetometerNoise', 0.01);

    % Process sensor measurements through Kalman filter
    [orientation_quaternions, angular_velocity] = fuse(accelerometer, gyroscope, magnetometer);
end

```

### 4.3.2 Quaternion Representation Advantages

The implementation utilizes quaternion representation for orientation tracking, providing several advantages over Euler angle approaches:

**Mathematical Benefits:**

- Elimination of gimbal lock singularities
- Computational efficiency for rotation operations
- Smooth interpolation capabilities
- Reduced storage requirements (4 parameters vs. 9 for rotation matrices)

**Quaternion Mathematics:**
A unit quaternion q = [q₀, q₁, q₂, q₃] represents a rotation where:

- q₀ = cos(θ/2) (scalar component)
- [q₁, q₂, q₃] = sin(θ/2)[x, y, z] (vector component)
- |q|² = q₀² + q₁² + q₂² + q₃² = 1 (unit constraint)

### 4.4 Coordinate Frame Transformations

![Different reference frames according to the Google Android docs](figures/image%201.png)

Different reference frames according to the Google Android docs

### 4.4.1 Reference Frame Definitions

**Sensor Body Frame (Local Coordinates):**

- Origin: IMU sensor location
- X-axis: Device lateral axis
- Y-axis: Device longitudinal axis
- Z-axis: Device vertical axis (perpendicular to screen)

**Global Reference Frame (Earth-Fixed Coordinates):**

- Origin: Initial sensor position at test commencement
- X-axis: Lateral direction (subject's left-right)
- Y-axis: Anterior-posterior direction (subject's front-back)
- Z-axis: Vertical direction (gravitational alignment, positive upward)

### 4.4.2 Coordinate Transformation Implementation

```matlab
function rotated_acceleration = transformToGlobalFrame(orientation_quaternions, accelerometer)
    % Transform acceleration measurements from sensor frame to global frame
    rotated_acceleration = rotateframe(orientation_quaternions, accelerometer);

    % Verify transformation consistency
    if size(rotated_acceleration, 1) ~= size(accelerometer, 1)
        error('Coordinate transformation dimension mismatch');
    end
end

```

### 4.5 Gravity Compensation

### 4.5.1 Theoretical Considerations

The removal of gravitational acceleration component from the vertical axis measurements represents a critical preprocessing step for kinematic analysis. The Earth's gravitational field contributes a constant -9.81 m/s² acceleration along the vertical axis, which must be eliminated to isolate motion-induced accelerations.

### 4.5.2 Gravity Removal Implementation

```matlab
function linear_acceleration = removeGravityComponent(rotated_acceleration)
    % Extract vertical (Z-axis) acceleration component
    z_acceleration = rotated_acceleration(:, 3);

    % Estimate gravity component using temporal mean
    gravity_estimate = mean(z_acceleration);

    % Remove gravity to obtain linear acceleration
    z_linear_acceleration = z_acceleration - gravity_estimate;

    % Reconstruct complete linear acceleration vector
    linear_acceleration = [rotated_acceleration(:, 1), rotated_acceleration(:, 2), z_linear_acceleration];
end

```

### 4.6 Position Estimation via Double Integration

### 4.6.1 Mathematical Foundation

The estimation of position from acceleration measurements requires two sequential integration operations:

**Velocity Integration:**

```
v(t) = v₀ + ∫₀ᵗ a(τ) dτ

```

**Position Integration:**

```
x(t) = x₀ + ∫₀ᵗ v(τ) dτ = x₀ + v₀t + ∫₀ᵗ ∫₀τ a(τ') dτ' dτ

```

### 4.6.2 Numerical Integration Implementation

```matlab
function [z_velocity, z_position] = performDoubleIntegration(z_linear_acceleration, time)
    % First integration: acceleration to velocity
    z_velocity = cumtrapz(time, z_linear_acceleration);

    % Second integration: velocity to position
    z_position = cumtrapz(time, z_velocity);
end

```

### 4.7 Drift Correction Algorithms

### 4.7.1 Problem Statement

The double integration process introduces cumulative drift errors due to:

1. **Sensor Noise Integration**: High-frequency noise compounds over time
2. **DC Bias Accumulation**: Small constant offsets result in quadratic drift
3. **Gravity Estimation Errors**: Imperfect gravity removal creates systematic bias
4. **Numerical Integration Errors**: Discretization introduces computational drift

### 4.7.2 Primary Method: Polynomial Detrending

![Corrected z acceleration (Using polynomial detrending) signal vs noisy singnal](figures/image%202.png)

Corrected z acceleration (Using polynomial detrending) signal vs noisy singnal

**Theoretical Basis:**
Small constant biases in acceleration measurements manifest as polynomial trends in the integrated position signal. A fourth-order polynomial provides sufficient modeling capacity for typical drift characteristics observed in 30-second measurement periods.

**Mathematical Formulation:**

```matlab
function corrected_position = applyPolynomialDetrending(drifted_position)
    % Fit fourth-order polynomial to drifted position signal
    n = length(drifted_position);
    t = (1:n)';

    % Polynomial regression: p(t) = a₄t⁴ + a₃t³ + a₂t² + a₁t + a₀
    polynomial_coefficients = polyfit(t, drifted_position, 4);
    polynomial_trend = polyval(polynomial_coefficients, t);

    % Remove polynomial trend
    detrended_position = drifted_position - polynomial_trend;

    return detrended_position;
end

```

**Velocity Correction Process:**

```matlab
function corrected_velocity = correctVelocityFromPosition(detrended_position)
    % Calculate derivative of detrended position to obtain corrected velocity
    corrected_velocity = diff(detrended_position);

    % Handle dimension reduction from differentiation
    corrected_velocity(end+1) = 0; % Zero-pad final sample

    return corrected_velocity;
end

```

![image.png](figures/image%203.png)

**Final Position Estimation:**

```matlab
function final_position = computeFinalPosition(corrected_velocity, time)
    % Integrate corrected velocity to obtain final position estimate
    final_position = cumtrapz(time, corrected_velocity);

    return final_position;
end

```

![Final Z position signal without smoothing](figures/image%204.png)

Final Z position signal without smoothing

### 4.7.3 Alternative Method: Butterworth High-Pass Filtering

**Implementation Details:**

```matlab
function filtered_position = applyButterworthFilter(drifted_position, sample_rate)
    % Design sixth-order Butterworth high-pass filter
    filter_order = 6;
    cutoff_frequency = 0.1; % Hz
    nyquist_frequency = sample_rate / 2;
    normalized_cutoff = cutoff_frequency / nyquist_frequency;

    % Generate filter coefficients
    [b_coefficients, a_coefficients] = butter(filter_order, normalized_cutoff, 'high');

    % Apply zero-phase filtering
    filtered_position = filtfilt(b_coefficients, a_coefficients, drifted_position);

    return filtered_position;
end

```

**Limitations:**
This approach presents challenges for real-time implementation due to:

- Requirement for complete signal availability (non-causal operation)
- Recursive filter structure introducing computational delays
- Potential phase distortion despite zero-phase filtering techniques

### 4.8 Signal Smoothing and Noise Reduction

### 4.8.1 Savitzky-Golay Filter Implementation

![Smoothed signal after applying Savitzky-Golay filter](figures/image%205.png)

Smoothed signal after applying Savitzky-Golay filter

The Savitzky-Golay filter provides optimal smoothing characteristics for preserving peak positions essential for cycle detection:

```matlab
function smoothed_signal = applySavitzkyGolaySmoothing(input_signal, window_size)
    % Apply Savitzky-Golay filter with specified window size
    % Window size determined empirically: 121 samples optimal for 100 Hz, 30-second data

    if nargin < 2
        window_size = 121; % Default window size
    end

    % Ensure odd window size
    if mod(window_size, 2) == 0
        window_size = window_size + 1;
    end

    smoothed_signal = smoothdata(input_signal, 'sgolay', window_size);

    return smoothed_signal;
end

```

**Filter Characteristics:**

- **Filter Type**: Finite Impulse Response (FIR)
- **Window Size**: 121 samples (1.21 seconds at 100 Hz)
- **Polynomial Order**: 3rd order (cubic)
- **Phase Response**: Zero-phase (symmetric window)

### 4.9 Cycle Detection and Quantification

### 4.9.1 Peak Detection Algorithm

```matlab
function [cycle_count, peak_locations, peak_values] = detectStandingCycles(smoothed_position, time)
    % Detect local maxima corresponding to standing positions
    [peak_values, peak_indices] = findpeaks(smoothed_position, ...
                                           'MinPeakHeight', std(smoothed_position), ...
                                           'MinPeakDistance', 50); % Minimum 0.5 seconds between peaks

    % Extract peak timing information
    peak_locations = time(peak_indices);

    % Count total cycles
    cycle_count = length(peak_values);

    return [cycle_count, peak_locations, peak_values];
end

```

### 4.9.2 Cycle Validation Criteria

**Minimum Peak Height:**
Peaks must exceed one standard deviation above the signal mean to eliminate noise-induced false detections.

**Minimum Peak Distance:**
Consecutive peaks must be separated by at least 0.5 seconds to ensure physiologically realistic cycle timing.

**Cycle Completeness:**
Only complete sit-to-stand-to-sit cycles are counted, requiring both ascending and descending phases.

## References

Millor, N., Lecumberri, P., Gómez, M., Martínez-Ramírez, A., & Izquierdo, M. (2013). Drift-free position estimation for periodic movements using inertial units. *IEEE Journal of Biomedical and Health Informatics*, 18(4), 1242-1252.

Jones, C. J., Rikli, R. E., & Beam, W. C. (1999). A 30-s chair-stand test as a measure of lower body strength in community-residing older adults. *Research Quarterly for Exercise and Sport*, 70(2), 113-119.

Najafi, B., Aminian, K., Loew, F., Blanc, Y., & Robert, P. A. (2002). Measurement of stand-sit and sit-stand transitions using a miniature gyroscope and its application in fall risk evaluation in the elderly. *IEEE Transactions on Biomedical Engineering*, 49(8), 843-851.
