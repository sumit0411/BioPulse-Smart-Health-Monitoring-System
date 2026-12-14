# BioPulse-Smart-Health-Monitoring-System

**An IoT-Based Healthcare Prototype**

BioPulse is an IoT-based healthcare prototype that integrates ESP32 biomedical sensors with a Java Swing desktop application to demonstrate smart health monitoring, emergency response management, and hydration reminders.

The system collects biomedical readings, processes sensor data, evaluates health conditions using rule-based triage logic, and provides local alerts through an integrated hardware and software environment.

## Project Overview

BioPulse combines embedded hardware and object-oriented Java software into a unified health-monitoring workflow.

The ESP32-based sensing unit collects pulse rate, estimated oxygen saturation (SpO₂), and ECG signals. The collected data is transmitted to a Java Swing application over a local Wi-Fi/TCP connection.

The desktop application validates incoming data, processes wearable readings, analyzes health conditions, maintains patient records, and manages emergency alert demonstrations and hydration reminders.

## Key Features

- Real-time biomedical sensor data acquisition
- Pulse rate and estimated SpO₂ monitoring
- ECG waveform monitoring and heart-rate calculation
- ESP32-to-Java communication through Wi-Fi and TCP
- Java Swing desktop monitoring dashboard
- Rule-based health analysis and age-aware triage
- Wearable reading input and sensor data fusion
- Sensor disagreement and stale-data detection
- Emergency alert simulation with acknowledgment (ACK)
- Manual SOS functionality
- Independent hydration reminders at 60-minute intervals
- Patient history management and local data persistence
- CSV import, export, and report storage
- Automated software testing and performance benchmarking

## Hardware Components

| Component | Purpose |
|---|---|
| ESP32 Development Board | Main controller and Wi-Fi communication |
| MAX30102 | Optical pulse-rate and estimated SpO₂ sensing |
| AD8232 | ECG waveform acquisition and heart-rate calculation |
| OLED Display | Local status and sensor information |
| Push Buttons (UP, SET, DOWN) | Navigation, acknowledgment, and SOS control |
| LEDs | Visual status indication |
| Buzzer | Audible alerts |
| Computer | Runs the Java Swing application |

**Optional Input:** Mi Band 8 wearable readings through manual entry or a compatible external relay.

## Software Technologies

- **Programming Languages:** Java, Arduino C++
- **Java Version:** Java 11 or later
- **Desktop Interface:** Java Swing
- **Embedded Platform:** ESP32
- **Communication Protocol:** TCP over Wi-Fi
- **Sensor Libraries:** MAX3010x / MAX30105, heartRate, SpO₂ algorithm, Adafruit GFX and SSD1306
- **Data Storage:** Java Object Serialization and CSV
- **Testing:** Custom Java test suites and performance benchmarks

## System Architecture

The project follows a modular architecture consisting of:

1. **Hardware Layer:** ESP32, MAX30102, AD8232, OLED, buttons, LEDs, and buzzer.
2. **Communication Layer:** Wi-Fi and TCP socket communication between ESP32 and Java.
3. **Processing Layer:** Packet validation, sensor fusion, health analysis, and triage evaluation.
4. **Application Layer:** Java Swing dashboard and user interaction.
5. **Management Layer:** Emergency handling, hydration reminders, and patient record storage.

## Object-Oriented Programming Concepts

The Java application demonstrates several core OOP concepts:

- Encapsulation
- Inheritance
- Abstraction
- Polymorphism
- Interfaces
- Exception Handling
- Multithreading
- Synchronization
- Object Serialization
- Model–View–Controller (MVC) Architecture
- Observer Design Pattern

## Project Structure

```text
BioPulse-Smart-Health-Monitoring-System/
│
├── BioPulse_Java_OOP/
│   └── src/
│       ├── model/
│       ├── exception/
│       ├── service/
│       ├── network/
│       ├── event/
│       ├── controller/
│       ├── ui/
│       ├── util/
│       └── tests/
│
├── BioPulse_ESP32/
│   └── BioPulse_ESP32.ino
│
├── Documentation/
│   ├── BioPulse_CSE222_Lab_Project_Report_Final.pdf
│   ├── BioPulse_V6_Hardware_Source_Code.pdf
│   └── BioPulse_V6_Software_Source_Code.pdf
│
└── README.md
```

## Testing and Verification

According to the project report, the recorded software verification includes:

- **94 automated software assertions passed**
- **0 recorded software test failures**
- **5 performance benchmark experiments**

The software tests cover data validation, health analysis, sensor fusion, TCP communication, emergency acknowledgment, hydration management, and data persistence.

These results represent software-level verification using synthetic data and local test environments, not clinical or physical hardware validation.

## Current Limitations

- Medical readings and triage thresholds have not been clinically validated.
- Physical hardware assembly and end-to-end hardware verification remain pending.
- Emergency SMS, phone calls, and escalation are simulated; no real calls or messages are dispatched.
- Direct Bluetooth integration with Mi Band 8 is not implemented.
- The current system supports a single-patient workflow.
- Local storage and TCP communication do not currently provide encryption or authentication.

## Future Improvements

- Complete physical hardware integration and testing.
- Improve sensor signal-quality assessment.
- Add secure data storage and encrypted communication.
- Explore direct wearable-device integration.
- Improve dashboard accessibility and multilingual support.
- Develop mobile application support.
- Implement consent-based real notification services.

## Disclaimer

BioPulse is an educational laboratory prototype developed for academic and engineering demonstration purposes. It is not a certified medical device, does not provide medical diagnosis, and must not replace professional medical care or emergency services.

## Academic Information

**Course:** CSE222 – Object Oriented Programming Lab  
**Department:** Computer Science and Engineering  
**University:** Daffodil International University  
**Section:** 69_B  
**Semester:** Fall 2026

## Project Team

| Name | Student ID | Position |
|---|---|---|
| Md. Ashraful Islam Sazal | 252-15-412 | Group Leader |
| Sumit Saha | 252-15-562 | Member |
| Maimuna Siddiki | 252-15-582 | Member |
| Nusrat Jahan | 252-15-505 | Member |
| Shifat Bin Muzahid | 252-15-399 | Member |

---

**BioPulse – Connecting IoT, Software Engineering, and Health Awareness.**
