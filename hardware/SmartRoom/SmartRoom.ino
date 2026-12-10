#include <DHT.h>
#include <Servo.h>

#define DHTPIN 2
#define DHTTYPE DHT11
#define BUTTON_PIN 4
#define LED_PIN 7
#define BUZZER_PIN 8
#define SERVO_PIN 9
#define MQ2_PIN A0

DHT dht(DHTPIN, DHTTYPE);
Servo doorServo;

// Seuils de sécurité
const float TEMP_THRESHOLD = 35.0;
const int SMOKE_THRESHOLD = 400;

// Angles du servomoteur de porte
const int DOOR_CLOSED_ANGLE = 0;
const int DOOR_OPEN_ANGLE = 90;

bool isDoorOpen = false;
bool alarmMuted = false;
bool currentDanger = false;

unsigned long lastSensorRead = 0;
const unsigned long SENSOR_INTERVAL = 2000;

void setup() {
  Serial.begin(9600);
  dht.begin();

  pinMode(BUTTON_PIN, INPUT_PULLUP); // Bouton entre D4 et GND
  pinMode(LED_PIN, OUTPUT);
  pinMode(BUZZER_PIN, OUTPUT);
  pinMode(MQ2_PIN, INPUT);

  digitalWrite(LED_PIN, LOW);
  digitalWrite(BUZZER_PIN, LOW);

  doorServo.attach(SERVO_PIN);
  doorServo.write(DOOR_CLOSED_ANGLE);
  isDoorOpen = false;

  Serial.println("SMARTROOM_V2_READY");
}

void loop() {
  // 1. Lecture instantanée du bouton d'acquittement (actif à LOW)
  if (currentDanger && !alarmMuted && digitalRead(BUTTON_PIN) == LOW) {
    alarmMuted = true;
    digitalWrite(LED_PIN, LOW);
    digitalWrite(BUZZER_PIN, LOW);
    delay(200); // Anti-rebond matériel
  }

  // 2. Lecture périodique des capteurs toutes les 2 secondes
  unsigned long now = millis();
  if (now - lastSensorRead < SENSOR_INTERVAL) {
    return;
  }
  lastSensorRead = now;

  float temperature = dht.readTemperature();
  float humidity = dht.readHumidity();
  int smoke = analogRead(MQ2_PIN);

  if (isnan(temperature) || isnan(humidity)) {
    Serial.println("ERROR_DHT");
    return;
  }

  currentDanger = (temperature >= TEMP_THRESHOLD) || (smoke >= SMOKE_THRESHOLD);

  if (currentDanger) {
    // État 2 & 3 : Danger détecté -> ouvrir impérativement la porte à 90°
    if (!isDoorOpen) {
      doorServo.write(DOOR_OPEN_ANGLE);
      isDoorOpen = true;
    }
    // Alarme sonore/visuelle active tant que l'habitant n'a pas acquitté
    if (!alarmMuted) {
      digitalWrite(LED_PIN, HIGH);
      digitalWrite(BUZZER_PIN, HIGH);
    } else {
      digitalWrite(LED_PIN, LOW);
      digitalWrite(BUZZER_PIN, LOW);
    }
  } else {
    // État 1 & 4 : Air sain -> couper alarme, réinitialiser acquittement et fermer la porte
    alarmMuted = false;
    digitalWrite(LED_PIN, LOW);
    digitalWrite(BUZZER_PIN, LOW);
    if (isDoorOpen) {
      doorServo.write(DOOR_CLOSED_ANGLE);
      isDoorOpen = false;
    }
  }

  // Protocole série v2.0 (6 champs CSV) :
  // temperature,humidity,smoke,danger,doorOpen,alarmMuted
  Serial.print(temperature, 2);
  Serial.print(",");
  Serial.print(humidity, 2);
  Serial.print(",");
  Serial.print(smoke);
  Serial.print(",");
  Serial.print(currentDanger ? 1 : 0);
  Serial.print(",");
  Serial.print(isDoorOpen ? 1 : 0);
  Serial.print(",");
  Serial.println(alarmMuted ? 1 : 0);
}
