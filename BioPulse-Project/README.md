# BioPulse - Dual-Sensor Smart Health Monitoring System (v2)

Pure Core Java (JDK only - no external libraries) + ESP32 firmware.
Course: CSE 221/222 Object Oriented Programming (Complex Engineering Problem project).

## Quick start (JDK 11+ required, tested on JDK 21)
| Action | Windows | Linux / Mac |
|---|---|---|
| Run GUI dashboard | double-click `BioPulse_Java_OOP/run_windows.bat` | `./run_linux_mac.sh` |
| Console mode | `run_windows.bat --console` | `./run_linux_mac.sh --console` |
| Run 34 automated tests | `run_windows.bat --test` | `./run_linux_mac.sh --test` |
| Run performance benchmark | `run_windows.bat --benchmark` | `./run_linux_mac.sh --benchmark` |

No hardware? Click **Simulate Reading...** in the GUI. Try 150 BPM / 88% to trigger the emergency banner.

## Connecting the ESP32
1. Laptop and ESP32 on the same Wi-Fi. Find the laptop IPv4 (`ipconfig` / `ifconfig`).
2. Put it in `serverIP` in `BioPulse_ESP32/BioPulse_ESP32.ino`, plus your Wi-Fi name/password, then upload.
3. Allow Java through the firewall on TCP port 5000.
4. The header turns green: "ESP32 ONLINE".

## Project structure (MVC)
```
src/
  model/       Person (abstract) <- PatientUser, Guardian | VitalRecord | TriageStatus (enum)
  exception/   BioPulseException <- InvalidPacket / InvalidVitals / InvalidProfile / Storage
  service/     HealthAnalyzer (interface) <- PredictiveTriageEngine <- AgeAwareTriageEngine
               AnalyzerType (factory enum), PacketParser, VitalStatistics,
               ReportStorageService (serialization, backup, CSV, log), AutoSaveService (thread)
  event/       VitalsListener (Observer interface)
  network/     ESP32SocketServer (Thread + thread pool), PacketHandler, ConnectionListener
  controller/  BioPulseController  (MVC controller; the only class views talk to)
  ui/          DashboardFrame (Swing view), VitalCard, TrendChartPanel, VitalTableModel,
               ConsoleView, UiTheme, BioPulseApp (entry point)
  util/        BenchmarkRunner (EP3 evidence)
  tests/       BioPulseTests (dependency-free test suite)
```
Runtime data is created in `biopulse_data/` (patient_state.ser, backups/, reports/, events.log).

## Network protocol (TCP, port 5000, newline-terminated text)
| Direction | Message | Meaning |
|---|---|---|
| ESP32 -> Java | `BPM:85,SPO2:98` | normal reading, every ~2 s |
| ESP32 -> Java | `BPM:85,SPO2:98,SOS:1` | manual SOS (optional field, see docs) |
| Java -> ESP32 | `ALERT_ON` / `ALERT_OFF` | emergency state / clear |
| Java -> ESP32 | `ERROR` | packet rejected (server keeps running) |

## Folders
- `BioPulse_Java_OOP/` - the Java project (v2, compiles and passes all tests)
- `BioPulse_ESP32/` - your original firmware, unchanged (see docs for recommended fixes)
- `docs/` - analysis, screenshots, benchmark output
- `_original_code_for_reference/` - your uploaded Java code (does NOT compile, kept for comparison)

> Educational prototype - not a certified medical device. Thresholds are for demonstration.
