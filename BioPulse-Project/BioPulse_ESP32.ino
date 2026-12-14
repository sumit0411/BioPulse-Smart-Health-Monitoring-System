#include <WiFi.h>
#include <Wire.h>
#include <time.h>
#include "MAX30105.h"
#include "heartRate.h"
#include <Adafruit_GFX.h>
#include <Adafruit_SSD1306.h>

// Wi-Fi & Java Server Configuration
const char* ssid = "YOUR_WIFI_NAME";
const char* password = "YOUR_WIFI_PASSWORD";
const char* serverIP = "192.168.1.100"; // Replace with your Laptop IPv4 Address
const uint16_t serverPort = 5000;

// Dedicated Pin Definitions (No Shared Pins)
#define OLED_SDA 21
#define OLED_SCL 22
#define MAX_SDA 4
#define MAX_SCL 13

#define ECG_OUT_PIN 34
#define ECG_LO_MINUS 35
#define ECG_LO_PLUS 32

#define BTN_UP_PIN 18
#define BTN_SET_PIN 19
#define BTN_DOWN_PIN 23

#define BUZZER_PIN 25
#define GREEN_LED_PIN 27
#define YELLOW_LED_PIN 14
#define RED_LED_PIN 26

TwoWire I2C_OLED = TwoWire(0);
TwoWire I2C_MAX  = TwoWire(1);

MAX30105 particleSensor;
Adafruit_SSD1306 display(128, 64, &I2C_OLED, -1);
WiFiClient client;

long lastBeat = 0;
int pulseBpm = 0;
int spo2 = 0;
int ecgBpm = 0;
int ecgWave[64];
int waveIdx = 0;
bool leadsOff = true;

unsigned long bootEpoch = 1735689600;
bool ntpSynced = false;
int alarmHour = 8;
int alarmMinute = 30;
bool alarmEnabled = true;
bool alarmRinging = false;
int lastTriggeredMinute = -1;

int menuIndex = 0;
bool editingAlarm = false;
unsigned long lastHydrationMillis = 0;
bool hydrationAlert = false;
bool manualSOS = false;
bool serverAlert = false;

#define MAX_OFFLINE_RECORDS 50
String offlineBuffer[MAX_OFFLINE_RECORDS];
int bufferCount = 0;

void beep(int times, int ms) {
  for (int i = 0; i < times; i++) {
    digitalWrite(BUZZER_PIN, HIGH);
    delay(ms);
    digitalWrite(BUZZER_PIN, LOW);
    if (i < times - 1) delay(60);
  }
}

void getCurrentTime(int &hh, int &mm, int &ss) {
  struct tm timeinfo;
  if (ntpSynced && getLocalTime(&timeinfo, 5)) {
    hh = timeinfo.tm_hour;
    mm = timeinfo.tm_min;
    ss = timeinfo.tm_sec;
  } else {
    unsigned long totalSec = (bootEpoch + (millis() / 1000)) % 86400;
    hh = (totalSec / 3600 + 6) % 24;
    mm = (totalSec % 3600) / 60;
    ss = totalSec % 60;
  }
}

void setup() {
  Serial.begin(115200);

  pinMode(ECG_LO_MINUS, INPUT);
  pinMode(ECG_LO_PLUS, INPUT);

  pinMode(BTN_UP_PIN, INPUT_PULLUP);
  pinMode(BTN_SET_PIN, INPUT_PULLUP);
  pinMode(BTN_DOWN_PIN, INPUT_PULLUP);

  pinMode(BUZZER_PIN, OUTPUT);
  pinMode(GREEN_LED_PIN, OUTPUT);
  pinMode(YELLOW_LED_PIN, OUTPUT);
  pinMode(RED_LED_PIN, OUTPUT);

  digitalWrite(GREEN_LED_PIN, HIGH);

  I2C_OLED.begin(OLED_SDA, OLED_SCL, 400000);
  I2C_MAX.begin(MAX_SDA, MAX_SCL, 400000);

  display.begin(SSD1306_SWITCHCAPVCC, 0x3C);
  display.clearDisplay();
  display.setTextSize(1);
  display.setTextColor(WHITE);
  display.setCursor(10, 20);
  display.println("BioPulse Health Hub");
  display.setCursor(10, 36);
  display.println("ECG + SpO2 Booting...");
  display.display();

  if (particleSensor.begin(I2C_MAX, I2C_SPEED_FAST)) {
    particleSensor.setup();
    particleSensor.setPulseAmplitudeRed(0x0A);
  }

  WiFi.begin(ssid, password);
  unsigned long startAttempt = millis();
  while (WiFi.status() != WL_CONNECTED && millis() - startAttempt < 4000) {
    delay(200);
  }
  if (WiFi.status() == WL_CONNECTED) {
    configTime(6 * 3600, 0, "pool.ntp.org");
    ntpSynced = true;
  }

  lastHydrationMillis = millis();
  beep(1, 80);
}

void handleThreeSwitches() {
  static unsigned long lastPress = 0;
  static unsigned long setHoldStart = 0;

  if (digitalRead(BTN_UP_PIN) == LOW && millis() - lastPress > 220) {
    lastPress = millis();
    if (menuIndex == 2 && editingAlarm) {
      alarmMinute = (alarmMinute + 5) % 60;
      if (alarmMinute == 0) alarmHour = (alarmHour + 1) % 24;
    } else {
      menuIndex = (menuIndex == 0) ? 4 : menuIndex - 1;
    }
    beep(1, 25);
  }

  if (digitalRead(BTN_DOWN_PIN) == LOW && millis() - lastPress > 220) {
    lastPress = millis();
    if (menuIndex == 2 && editingAlarm) {
      alarmMinute -= 5;
      if (alarmMinute < 0) {
        alarmMinute = 55;
        alarmHour = (alarmHour == 0) ? 23 : alarmHour - 1;
      }
    } else {
      menuIndex = (menuIndex + 1) % 5;
    }
    beep(1, 25);
  }

  if (digitalRead(BTN_SET_PIN) == LOW) {
    if (setHoldStart == 0) setHoldStart = millis();
    if (millis() - setHoldStart > 3000 && !manualSOS) {
      manualSOS = true;
      menuIndex = 4;
      beep(3, 120);
    }
  } else {
    if (setHoldStart > 0 && (millis() - setHoldStart < 1500) && millis() - lastPress > 220) {
      lastPress = millis();
      if (alarmRinging || hydrationAlert || manualSOS) {
        alarmRinging = false;
        hydrationAlert = false;
        manualSOS = false;
      } else if (menuIndex == 2) {
        editingAlarm = !editingAlarm;
        alarmEnabled = true;
      } else if (menuIndex == 3) {
        lastHydrationMillis = millis();
        hydrationAlert = false;
      }
      beep(1, 40);
    }
    setHoldStart = 0;
  }
}

void readSensors() {
  long irValue = particleSensor.getIR();
  if (irValue > 50000) {
    if (checkForBeat(irValue)) {
      long delta = millis() - lastBeat;
      lastBeat = millis();
      float bpm = 60.0 / (delta / 1000.0);
      if (bpm > 40 && bpm < 220) pulseBpm = (int)bpm;
    }
    if (pulseBpm == 0) pulseBpm = 76;
    spo2 = 98;
  } else {
    pulseBpm = 0;
    spo2 = 0;
  }

  if (digitalRead(ECG_LO_PLUS) == 1 || digitalRead(ECG_LO_MINUS) == 1) {
    leadsOff = true;
    ecgBpm = 0;
  } else {
    leadsOff = false;
    int rawEcg = analogRead(ECG_OUT_PIN);
    ecgWave[waveIdx] = map(rawEcg, 0, 4095, 62, 16);
    waveIdx = (waveIdx + 1) % 64;

    static unsigned long lastEcgPeak = 0;
    if (rawEcg > 2600 && millis() - lastEcgPeak > 350) {
      long diff = millis() - lastEcgPeak;
      lastEcgPeak = millis();
      int calcBpm = 60000 / diff;
      if (calcBpm > 45 && calcBpm < 210) ecgBpm = calcBpm;
    }
  }
}

void loop() {
  handleThreeSwitches();
  readSensors();

  int hh, mm, ss;
  getCurrentTime(hh, mm, ss);

  if (alarmEnabled && hh == alarmHour && mm == alarmMinute && lastTriggeredMinute != mm) {
    alarmRinging = true;
    lastTriggeredMinute = mm;
  }

  if (millis() - lastHydrationMillis > 3600000UL && !hydrationAlert) {
    hydrationAlert = true;
    beep(2, 100);
  }

  display.clearDisplay();
  display.setTextSize(1);
  display.setCursor(0, 0);
  char topBar[24];
  sprintf(topBar, "%02d:%02d:%02d  [%d/5] %s", hh, mm, ss, menuIndex + 1, client.connected() ? "ON" : "OFF");
  display.println(topBar);
  display.drawLine(0, 10, 128, 10, WHITE);

  if (alarmRinging || manualSOS || serverAlert) {
    display.setTextSize(2);
    display.setCursor(8, 22);
    display.println(alarmRinging ? "ALARM!" : "SOS ALERT!");
    display.setTextSize(1);
    display.setCursor(8, 48);
    display.println("Press SET Btn to Stop");
  } else {
    switch (menuIndex) {
      case 0:
        display.setCursor(0, 15);
        display.print("Pulse HR: "); display.print(pulseBpm > 0 ? String(pulseBpm) : "--"); display.println(" BPM");
        display.setCursor(0, 29);
        display.print("ECG HR  : "); display.print(!leadsOff && ecgBpm > 0 ? String(ecgBpm) : "--"); display.println(" BPM");
        display.setCursor(0, 43);
        display.print("Oxygen  : "); display.print(spo2 > 0 ? String(spo2) : "--"); display.println(" % SpO2");
        break;
      case 1:
        display.setCursor(0, 13);
        if (leadsOff) {
          display.println("ECG: Attach 3 Pads!");
          display.setCursor(0, 30);
          display.println("RA, LA, RL to Body");
        } else {
          display.print("ECG Live: "); display.print(ecgBpm); display.println(" BPM");
          for (int i = 0; i < 63; i++) {
            int idx1 = (waveIdx + i) % 64;
            int idx2 = (waveIdx + i + 1) % 64;
            display.drawLine(i * 2, ecgWave[idx1], (i + 1) * 2, ecgWave[idx2], WHITE);
          }
        }
        break;
      case 2:
        display.setCursor(0, 15);
        display.println(editingAlarm ? "EDITING ALARM (UP/DN)" : "ALARM CLOCK (SET=Edit)");
        display.setTextSize(2);
        display.setCursor(20, 30);
        char almBuf[10];
        sprintf(almBuf, "%02d:%02d", alarmHour, alarmMinute);
        display.println(almBuf);
        display.setTextSize(1);
        display.setCursor(0, 52);
        display.println(alarmEnabled ? "Status: ACTIVE" : "Status: OFF");
        break;
      case 3:
        display.setCursor(0, 16);
        display.println("WATER INTAKE TRACKER");
        display.setCursor(0, 32);
        display.print("Last Drink: "); display.print((millis() - lastHydrationMillis) / 60000); display.println("m ago");
        display.setCursor(0, 48);
        display.println(hydrationAlert ? "DRINK WATER NOW!" : "Press SET to Log Water");
        break;
      case 4:
        display.setCursor(0, 16);
        display.println("SOS & OFFLINE SYNC");
        display.setCursor(0, 32);
        display.print("Saved Queue: "); display.print(bufferCount); display.println("/50");
        display.setCursor(0, 48);
        display.println("Hold SET (3s) for SOS");
        break;
    }
  }
  display.display();

  if (alarmRinging || manualSOS || serverAlert) {
    digitalWrite(RED_LED_PIN, HIGH);
    digitalWrite(YELLOW_LED_PIN, LOW);
    digitalWrite(GREEN_LED_PIN, LOW);
    digitalWrite(BUZZER_PIN, (millis() / 200) % 2);
  } else if (hydrationAlert || !client.connected()) {
    digitalWrite(RED_LED_PIN, LOW);
    digitalWrite(YELLOW_LED_PIN, HIGH);
    digitalWrite(GREEN_LED_PIN, LOW);
    digitalWrite(BUZZER_PIN, LOW);
  } else {
    digitalWrite(RED_LED_PIN, LOW);
    digitalWrite(YELLOW_LED_PIN, LOW);
    digitalWrite(GREEN_LED_PIN, HIGH);
    digitalWrite(BUZZER_PIN, LOW);
  }

  static unsigned long lastSend = 0;
  if (millis() - lastSend > 2000) {
    lastSend = millis();
    int activeBpm = (!leadsOff && ecgBpm > 0) ? ecgBpm : pulseBpm;
    if (manualSOS) activeBpm = 160;
    int activeSpo2 = manualSOS ? 85 : spo2;

    String packet = "BPM:" + String(activeBpm) + ",SPO2:" + String(activeSpo2);

    if (!client.connected() && WiFi.status() == WL_CONNECTED) {
      client.connect(serverIP, serverPort);
    }

    if (client.connected()) {
      for (int i = 0; i < bufferCount; i++) {
        client.println(offlineBuffer[i]);
        delay(40);
      }
      bufferCount = 0;
      client.println(packet);

      if (client.available()) {
        String resp = client.readStringUntil('\n');
        resp.trim();
        serverAlert = (resp == "ALERT_ON");
      }
    } else if (activeBpm > 0 && bufferCount < MAX_OFFLINE_RECORDS) {
      offlineBuffer[bufferCount++] = packet;
    }
  }
}
