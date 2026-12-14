# BioPulse-Smart-Health-Monitoring-System


An IoT-based healthcare prototype that integrates ESP32 biomedical sensors with a Java Swing desktop application for health monitoring, sensor-data analysis, emergency-response simulation, and hydration reminders.

## Project Overview

**BioPulse** is an educational IoT-based health monitoring prototype developed for the **CSE222 – Object Oriented Programming Lab** course at Daffodil International University.

The system combines biomedical sensor readings from an ESP32 with a Java-based desktop application. It processes vital information, evaluates health status using rule-based triage logic, displays monitoring information through a graphical interface, and demonstrates an acknowledgment-based emergency workflow.

The project also explores sensor-data comparison, local data storage, historical records, and hydration reminders.

> **Important:** BioPulse is an educational prototype, not a certified medical device. Its readings and triage rules are not clinically validated and must not be used for medical diagnosis or treatment.

## Key Features

### 1. Health Monitoring
- Monitors heart rate (BPM).
- Estimates blood oxygen saturation (SpO₂).
- Acquires and displays an ECG waveform locally through the ESP32.
- Uses ECG-derived and optical pulse-rate information.
- Displays vital information through a Java Swing dashboard.

### 2. Sensor Data Processing
- Receives structured sensor packets through TCP communication.
- Validates incoming data before processing.
- Detects missing, invalid, or unavailable sensor readings.
- Compares readings from different input sources.
- Identifies sudden changes and possible disagreements between readings.

### 3. Age-Aware Health Triage
- Evaluates readings using rule-based health-status logic.
- Supports different status levels:
  - No Signal
  - Normal
  - Warning
  - Warning – Sudden Change
  - Critical Emergency
- Uses patient age as part of the triage evaluation.
- Provides status information for demonstration purposes only.

### 4. Wearable Data Support
- Supports manual wearable-reading input.
- Supports historical wearable-data import through CSV.
- Includes a wearable simulator for demonstration.
- Supports compatible external relay input through the defined data interface.
- Checks wearable-data freshness before using it in sensor comparison or fusion.

**Mi Band limitation:** The project does not provide direct Mi Band Bluetooth integration. Wearable readings are supplied through manual entry, CSV import, or a compatible external relay. The simulator is a demonstration tool, not a real Mi Band connection.

### 5. Emergency Response Simulation
- Supports manual SOS activation.
- Demonstrates emergency alerts based on critical readings.
- Uses an acknowledgment (ACK) mechanism.
- Supports a timed escalation workflow.
- Prevents repeated processing of the same incident through emergency-state handling.

**Emergency-service limitation:** SMS notifications, phone calls, and 999 escalation are simulated and logged locally. The application does not actually send SMS messages, dial phone numbers, or contact emergency services.

### 6. Hydration Management
- Provides a hydration reminder after 60 minutes have elapsed since the last logged drink.
- Allows the user to log water intake.
- Resets the reminder timer after a drink is logged.
- Maintains hydration-reminder functionality independently of the health-monitoring workflow.

The reminder uses a fixed interval and manual logging. It does not measure actual fluid consumption or provide personalized hydration advice.

### 7. Data Management
- Maintains patient vital-reading history.
- Uses bounded history to limit memory usage.
- Saves and restores patient information locally.
- Supports CSV import and export.
- Supports historical-data handling separately from live sensor input.
- Uses background saving to reduce unnecessary interface delays.

### 8. User Interface
- Java Swing desktop dashboard.
- Vital-sign display cards.
- Trend-chart visualization.
- Historical reading table.
- Status and alert indicators.
- Console-based interface option.

## Hardware Components

| Component | Purpose |
|---|---|
| ESP32 Development Board | Sensor data acquisition and Wi-Fi/TCP communication |
| MAX30102 | Optical pulse and estimated SpO₂ measurement |
| AD8232 | ECG signal acquisition |
| OLED Display | Local status, waveform, and reminder display |
| Push Buttons (UP, SET, DOWN) | User interaction and acknowledgment |
| LEDs | Visual status indication |
| Buzzer | Audible alerts |
| Computer | Runs the Java Swing application |

**Hardware safety note:** Actual module ratings, power requirements, wiring, and electrical isolation must be verified before connecting hardware. Unverified ECG electronics must not be connected to a person.

## Software Technologies

| Technology | Purpose |
|---|---|
| Java | Main desktop application |
| Java Swing | Graphical user interface |
| ESP32 Arduino C++ | Embedded firmware |
| TCP/IP over Wi-Fi | Communication between ESP32 and Java application |
| Java I/O and Serialization | Local data storage |
| CSV | Wearable-data import and record export |
| UML | System design and documentation |
| Git & GitHub | Version control and project hosting |

The Java application listens on **TCP port 5000** for incoming sensor communication.

## System Architecture

BioPulse consists of two main parts:

**1. ESP32 Hardware and Firmware**
- Collects optical sensor readings.
- Acquires ECG signals.
- Displays local information through the OLED.
- Handles buttons, LEDs, and buzzer.
- Sends structured sensor packets over Wi-Fi/TCP.

**2. Java Desktop Application**
- Receives and parses incoming TCP packets.
- Validates sensor data.
- Processes wearable and historical readings.
- Performs sensor fusion and rule-based triage.
- Manages emergency and hydration workflows.
- Displays information through the Swing dashboard.
- Stores patient information and reading history locally.

### Communication Flow

```text
MAX30102 ──┐
           │
AD8232 ────┼──> ESP32
           │      │
OLED ──────┤      │
Buttons ───┤      │
LED/Buzzer ┘      │
                  │
             Wi-Fi / TCP
                  │
                  ▼
          Java Desktop App
                  │
        ┌─────────┼──────────┐
        ▼         ▼          ▼
    Validation  Triage    Sensor Fusion
        │         │          │
        └─────────┼──────────┘
                  │
                  ▼
          Java Swing Dashboard
                  │
       ┌──────────┼───────────┐
       ▼          ▼           ▼
    Alerts     Hydration    Local Storage
  Simulation   Reminder     & History
```

## Java Application Structure

The Java application contains 41 source files organized into the following packages:

```text
BioPulse_Java_OOP/
└── src/
    ├── model/
    ├── exception/
    ├── service/
    ├── network/
    ├── event/
    ├── controller/
    ├── ui/
    ├── util/
    └── tests/
```

### Package Responsibilities

| Package | Responsibility |
|---|---|
| `model` | Patient, guardian, wearable, and vital-record models |
| `exception` | Custom exception handling |
| `service` | Triage, emergency, hydration, fusion, and storage services |
| `network` | TCP server, connection handling, and packet processing |
| `event` | Listener interfaces and event communication |
| `controller` | Coordinates application components |
| `ui` | Swing dashboard, console view, charts, and UI components |
| `util` | Benchmarking and wearable simulation |
| `tests` | Automated software tests |

## Hardware Firmware Structure

The firmware source is located at:

```text
BioPulse_ESP32/
└── BioPulse_ESP32.ino
```

The firmware is written in Arduino C++ for the ESP32 development board.

## Object-Oriented Programming Concepts

BioPulse demonstrates several concepts from the Object-Oriented Programming course:

- **Encapsulation:** Protects object data through private fields and controlled methods.
- **Inheritance:** Uses a common `Person` class for patient and guardian models.
- **Abstraction:** Uses abstract classes and interfaces to separate responsibilities.
- **Polymorphism:** Supports interchangeable health-analysis implementations.
- **Exception Handling:** Uses custom exceptions to handle invalid packets, profiles, readings, and storage errors.
- **Multithreading:** Handles networking, timers, and background operations.
- **Synchronization:** Protects shared patient and emergency data.
- **Serialization:** Saves and restores patient information.
- **MVC Architecture:** Separates application data, control logic, and presentation.

### Design Patterns and Architecture
- Model–View–Controller (MVC)
- Observer-style event/listener communication
- Strategy-style health-analysis and fusion policies

## Communication Protocol

The ESP32 sends structured data to the Java application over TCP.

- **Protocol:** TCP over Wi-Fi
- **Java listening port:** `5000`
- **Data format:** Structured text packets

Example of a synthetic sensor packet:

```text
BPM:82,SPO2:98,PULSE:82,ECG:80,V:5
```

The application also recognizes protocol messages for functions such as SOS, wearable readings, historical data, hydration logging, and incident-specific acknowledgment.

The example above is a synthetic packet for demonstrating the communication format, not a real patient measurement.

## Testing and Performance Evaluation

The project report records the following Java software verification results:

| Test Group | Passed | Failed |
|---|---:|---:|
| BioPulseTests | 67 | 0 |
| EmergencyTests | 27 | 0 |
| **Total** | **94** | **0** |

The recorded software tests cover:
- Input validation and malformed packets.
- Patient profiles and vital records.
- Sensor-data fusion and freshness checks.
- CSV import and data persistence.
- TCP communication.
- Emergency acknowledgment and timeout handling.
- Hydration logging and reminder behavior.
- Historical-data handling.

The report also documents five performance benchmark experiments.

**Testing limitation:** These results represent recorded software-level tests using synthetic data, local sockets, and temporary storage. They do not establish physical sensor accuracy, successful end-to-end hardware integration, or clinical reliability. Physical firmware compilation, live sensor behavior, electrical isolation, and hardware testing remain unverified in the supplied project evidence.

## Limitations

- The system is not clinically validated or medically certified.
- Triage thresholds are prototype rules, not medical recommendations.
- Direct Mi Band Bluetooth integration is not implemented.
- Emergency SMS, calls, and 999 escalation are simulated only.
- Physical hardware integration and live sensor accuracy require further verification.
- Local data and TCP traffic are not encrypted or authenticated.
- The current application supports a single-patient workflow.
- Hydration reminders use a fixed interval and manual logging.
- Benchmark results are based on synthetic workloads, not clinical performance.

## Future Improvements

- Direct wearable-device integration through a supported and secure interface.
- Improved sensor signal-quality assessment.
- Clinical comparison using appropriate reference equipment.
- Safe electrical isolation and hardware validation.
- Encrypted communication and secure local data storage.
- Multi-patient support and access control.
- Configurable hydration reminders.
- Improved alert accessibility and Bangla-language support.
- Mobile application support.
- Properly safeguarded real emergency-notification integration.

## Academic Information

**Course:** CSE222 – Object Oriented Programming Lab  
**Project:** BioPulse – Smart Health Monitoring, Emergency Response & Hydration Management System  
**Department:** Computer Science and Engineering  
**University:** Daffodil International University  
**Section:** 69_B  
**Semester:** Fall 2026

## Project Team

| Name | Student ID | Role |
|---|---|---|
| Md. Ashraful Islam Sazal | 252-15-412 | Group Leader |
| Sumit Saha | 252-15-562 | Member |
| Maimuna Siddiki | 252-15-582 | Member |
| Nusrat Jahan | 252-15-505 | Member |
| Shifat Bin Muzahid | 252-15-399 | Member |

## Disclaimer

BioPulse is developed strictly for academic and educational purposes as an IoT and Object-Oriented Programming laboratory project.

It is not a substitute for professional medical equipment, clinical assessment, or emergency services. Do not rely on its readings or alerts to make medical decisions or delay seeking emergency assistance.

Do not upload real patient records, personal contact information, passwords, or other private data to a public repository.

## License

No open-source license has been specified for this project yet. All rights remain with the project authors unless a license is added.

---

**Developed as an academic project for CSE222 – Object Oriented Programming Lab**  
**Department of Computer Science and Engineering**  
**Daffodil International University**
