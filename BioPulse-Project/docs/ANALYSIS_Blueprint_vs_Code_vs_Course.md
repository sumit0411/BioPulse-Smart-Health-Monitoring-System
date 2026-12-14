# BioPulse - Analysis: Blueprint vs. Uploaded Code vs. Course Requirements

## 1. Result of checking the ORIGINAL uploaded code
**It did not compile: 23 errors.** Cause: string literals such as `"\n---"` contained a real line break
inside the quotes (in BioPulseApp.java and ESP32SocketServer.java). Fixed in v2.

## 2. Blueprint -> does the code support it?
| Blueprint item | Original code | v2 |
|---|---|---|
| Pin map (OLED 21/22, MAX30102 4/13, ECG 34/35/32, buttons 18/19/23, buzzer 25, LEDs 27/14/26) | Matches the .ino exactly | unchanged |
| 5 OLED screens, alarm clock, 1 h water reminder, SOS hold 3 s, 50-record offline buffer | Implemented in .ino | unchanged |
| TCP port 5000, `BPM:..,SPO2:..`, reply `ALERT_ON` | Yes (but code did not compile) | Yes, tested end-to-end |
| 4 triage states + thresholds (130/45/90, jump 35) | Yes, as Strings | Yes, as enum, boundary-tested |
| Abstract Person -> PatientUser (Encapsulation, Inheritance) | Yes | Yes + Guardian subclass |
| HealthAnalyzer interface (Polymorphism) | Only 1 implementation (no real polymorphism) | 2 implementations, swappable at runtime |
| Background thread, port 5000 | One thread, one device at a time, `esp32Connected` never reset | Thread + thread pool, timeout, correct connect/disconnect |
| "Automatic backup (.ser)" | Only overwrote one file on EVERY packet; no backups | AutoSave thread + timestamped backups (last 10) |
| CSV for doctor | Yes | Yes, UTF-8 BOM (Excel-safe), patient header, Source column |
| Console controller | Yes | Yes + full Swing GUI |
| Offline sync (data stored while Wi-Fi is down) | Java stamped old data with arrival time, indistinguishable | Burst detection -> source = OFFLINE_SYNC (true timestamps need firmware change) |
| Manual SOS | Firmware fakes 160 BPM / 85% | Java accepts `SOS:1` flag (firmware tweak below) |

## 3. Honest hardware/firmware findings (code was NOT changed - you asked for software only)
1. **SpO2 is fake.** `spo2 = 98;` and `pulseBpm = 76` when no beat detected. The blueprint claims SpO2 is measured.
   Fix: SparkFun `spo2_algorithm.h` (Red + IR buffers), or state in the report that SpO2 is simulated/estimated.
2. **ECG BPM uses a fixed threshold (`raw > 2600`)** - unreliable (baseline wander, noise). Use an adaptive
   threshold or Pan-Tompkins-style peak detection; add a simple band-pass filter.
3. ECG waveform is shown only on the OLED; it is not sent to Java.
4. Server replies are ignored for yellow LED: the firmware understands only `ALERT_ON`; WARNING states do not light yellow.
5. During an offline flush the firmware reads just one reply, leaving stale replies in the socket buffer.
6. Optional one-line change for real SOS: `String packet = "BPM:" + ... + ",SPO2:" + ...; if (manualSOS) packet += ",SOS:1";`
   and remove the fake 160/85 values.
7. Pins are fine: ECG on ADC1 (GPIO 34/35/32) avoids the ADC2-vs-Wi-Fi conflict; other pins are used digitally.

## 4. Course (CSE 221 / CSE 222 CEP guideline) -> compliance
| Requirement from slides | Original | v2 |
|---|---|---|
| **GUI (JavaFX / Swing)** - mandatory | MISSING (console only) | Swing dashboard |
| **MVC or similar pattern** | No | MVC + Observer |
| Encapsulation, Inheritance, Polymorphism, Abstraction | Partly | Yes (abstract class, interface, 2 inheritance chains, enum) |
| **Custom exception handling** (Lesson 18) | MISSING (empty `catch` blocks) | 5-class checked hierarchy, no swallowed errors |
| File I/O + serialization (Lesson 19) | Yes | Yes, atomic write, backups, CSV, log |
| Thread class + Runnable (Lesson 20) | Thread only | Thread (server), Runnable sessions, thread pool, scheduled worker |
| Synchronization (Lesson 21) | `synchronized` methods | + atomic critical section, synchronized serialization, tested with 8 threads |
| wait()/notify() (Lesson 21) | not used | not used (optional: producer-consumer queue between socket threads and UI) |
| TCP ServerSocket (Lesson 22) | Yes | Yes |
| EP2 trade-offs documented | No | Yes - see report-ready list below |
| EP3 testing / measurements / UML | No | 34 tests + benchmark; UML goes in the report |
| Deliverables: report, source zip, slides | - | zip done; report + slides next |

### Trade-offs (EP2) already implemented in code, to be written up in the report
- Durability vs responsiveness: save every packet vs batched auto-save (measured 204x less I/O).
- Memory vs completeness: history capped at 10,000 records.
- Accuracy vs noise: repeated NO_SIGNAL packets collapsed.
- Simplicity vs capability: standard vs age-aware triage (Strategy pattern).
- Safety vs false alarms: thresholds are constructor parameters.
- Scalability vs complexity: thread pool of 4 sessions instead of a thread per socket.

## 5. Measured results (docs/benchmark_results.txt)
Triage 21 ns/evaluation; 8 threads x 5,000 records with no lost update; save of 10,000 records 30 ms (459 KB);
TCP round trip avg 0.16 ms (p95 0.28 ms); save-per-packet vs auto-save 376 ms vs 1.8 ms.
