%Importing raw data obtained from Android device Moto g 5g plus
acc_data =  readtable('./acc_data.csv');
gyro_data =  readtable('./gyro_data.csv');
mag_data =  readtable('./mag_data.csv');

% Data labels for each row : (x,y,z,sample timestamp) 
sample_rate = 100 ; 
sample_size = 30 * sample_rate; 
time = (0:(sample_size-1))'/sample_rate;

% Normalizing accelerometer data 
accelerometer = table2array(acc_data(1:sample_size, [1 2 3]));
gyroscope = table2array(gyro_data(1:sample_size, [1 2 3]));
magnetometer = table2array(mag_data(1:sample_size, [1 2 3]));

%According documents a Kalman filter has been applied 
%for signal fusion and elimination of the drift effect introduced to sensors. 
%We use NED as our sensor reference frame
fuse = ahrsfilter('ReferenceFrame','NED','SampleRate',sample_rate);
[orientation_quaternions,agular_velocity] = fuse(accelerometer,gyroscope,magnetometer);

%The orientation is represented in two wasys
%1.Quaternions
%2.Rotation matrix
%Regarding the performance of the calculations, using quaternion is more
%efficient because of it lowers the amount operations required to reframe
%the acceleration to ecef reference frame.
%Now the axes are aligned, we can remove the gravity component from Z axis
%by subtracting the mean value. 
rotated_acceleration = rotateframe(orientation_quaternions,accelerometer);
z_linear_acceleration = rotated_acceleration(:,3) - mean(rotated_acceleration(:,3));
linear_acceleration = [rotated_acceleration(:,1),rotated_acceleration(:,2),z_linear_acceleration];

%We integrate z_acceleration two times to get subject's displacement along Z axis.
%Errors caused by drift are accumulated due to consequtive integration.
%In this method we try to rectify and smooth the resulting signal in each
%integration step.

%Double integration without correction that produces drifted data
z_velocity_drifted = cumtrapz(time,z_linear_acceleration);
z_position_drifted = cumtrapz(time,z_velocity_drifted);

%First method of baseline noise removal: 

%We remove the 4th-degree polynomial trend caused by the gravity
%component.

%Detrending 4th-degree polynomial from z position 
z_position_detrended = detrend(z_position_drifted,4);

figure(1)
title('4th Degree Polynomial Trend Removal')
plot(time,z_position_detrended,time,z_position_drifted)
xlabel('Time')
ylabel('Z-Position')
legend('Dtrended Position Signal','Drifted Position Signal')

%By calculating the derivative of position we get a correct velocity signal
z_velocity_corrected = diff(z_position_detrended);
z_velocity_corrected(end+1,1) = 0;


figure(2);
plot(time,z_velocity_corrected,time,z_velocity_drifted);
xlabel('Time')
ylabel('Z-Velocity')
title('Adjusted Z-Velocity Signal With Comparison')
legend('Adjusted Z-Velocity','Drifted Velocity Signal')

%Due to difference in scaling we show adjusted velocity signal alone here
figure(3);
plot(time,z_velocity_corrected);
xlabel('Time')
ylabel('Z-Velocity')
title('Adjusted Z-Velocity Signal')

%Now we integrate z velocity signal to achieve a correct z position signal
z_position_corrected = cumtrapz(time,z_velocity_corrected);

figure(4);
plot(time,z_position_corrected);
xlabel('Time')
ylabel('Z-Position')
title('Corrected Z-Position Signal');

%z position signal interpolation with local extrema knots via cubic splines
% z position signal smoothing using Savitzky-Golay filter 
z_position_interpolated = smoothdata(z_position_corrected,'sgolay',121);

figure(4);
plot(time,z_position_interpolated)
xlabel('Time')
ylabel('Z-Position Signal Smoothed')
title('Corrected Z-Position Signal');

%We can count number of local maxiums to get number of cycles
local_maximums = findpeaks(z_position_interpolated,time);
cycle_count = size(local_maximums);


%Second method of baseline noise removal: 

%We use a butteworth highpass IIR filter to cancel out the noise introduced in each
%integration step 
[z_velocity_b_coeff , z_velocity_a_coeff] = butter(6,(0.1/30),'high');
z_velocity_corrected_butterworth = filtfilt(z_velocity_b_coeff,z_velocity_a_coeff,z_position_drifted);

%Integration of z velocity signal to get correct z position signal
z_position_corrected_butterworth = cumtrapz(time,z_velocity_corrected_butterworth);

figure(5);
plot(time,z_position_corrected_butterworth)
findpeaks(z_position_corrected_butterworth,time);
xlabel('Time')
ylabel('Z-Position Corrected Using Butterworth IIR Filter')
title('Corrected Z-Position Signal');




