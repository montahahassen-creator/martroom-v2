import argparse
import time
import requests
import serial
from config import API_URL, BAUD_RATE, SERIAL_PORT, SERIAL_TIMEOUT


def parse_measurement(line: str):
    parts = line.strip().split(",")
    if len(parts) != 6:
        return None
    try:
        temperature = float(parts[0])
        humidity = float(parts[1])
        smoke = int(parts[2])
        danger = parts[3] == "1"
        door_open = parts[4] == "1"
        alarm_muted = parts[5] == "1"
        if not (-20 <= temperature <= 100 and 0 <= humidity <= 100 and 0 <= smoke <= 1023):
            return None
        return {
            "temperature": temperature,
            "humidity": humidity,
            "smoke": smoke,
            "danger": danger,
            "doorOpen": door_open,
            "alarmMuted": alarm_muted,
        }
    except ValueError:
        return None


def send_measurement(data: dict):
    try:
        response = requests.post(API_URL, json=data, timeout=5)
        response.raise_for_status()
        print("Réponse Backend :", response.status_code, "|", data)
        return True
    except requests.RequestException as error:
        print("Backend indisponible :", error)
        time.sleep(2)
        return False


def run_serial(port: str, baud_rate: int):
    print(f"SmartRoom Gateway v2.0 démarrée ({port} @ {baud_rate} bauds)")
    try:
        arduino = serial.Serial(port, baud_rate, timeout=SERIAL_TIMEOUT)
    except serial.SerialException as error:
        print("Erreur port série :", error)
        print("Vérifiez SERIAL_PORT et fermez le Serial Monitor dans Arduino IDE.")
        return

    time.sleep(2)
    try:
        while True:
            line = arduino.readline().decode("utf-8", errors="replace").strip()
            if not line or line in ("SMARTROOM_V2_READY", "SMARTROOM_READY", "ERROR_DHT"):
                continue
            data = parse_measurement(line)
            if data is None:
                print("Ligne ignorée :", line)
                continue
            print("Mesure reçue :", data)
            send_measurement(data)
    except KeyboardInterrupt:
        print("Arrêt de la passerelle")
    finally:
        arduino.close()


def run_simulation():
    """Simule les scénarios T1 -> T2 -> T3 -> T4 sans Arduino connecté."""
    sequence = [
        ("T1 - Air sain", "23.40,48.00,120,0,0,0"),
        ("T1 - Air sain", "23.80,47.50,135,0,0,0"),
        ("T2 - Danger détecté", "36.50,45.00,450,1,1,0"),
        ("T3 - Alerte acquittée (bouton D4)", "36.20,45.50,430,1,1,1"),
        ("T4 - Retour à la normale", "24.10,49.00,140,0,0,0"),
    ]
    print("SmartRoom Gateway v2.0 — Mode simulation (Ctrl+C pour arrêter)")
    idx = 0
    try:
        while True:
            label, frame = sequence[idx % len(sequence)]
            data = parse_measurement(frame)
            print(f"[SIMULATION] {label} -> {frame}")
            if data:
                send_measurement(data)
            idx += 1
            time.sleep(3)
    except KeyboardInterrupt:
        print("Arrêt de la simulation")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description="SmartRoom v2.0 Serial Gateway")
    parser.add_argument("--port", default=SERIAL_PORT, help="Port COM Arduino (ex: COM3)")
    parser.add_argument("--simulate", action="store_true", help="Simuler des trames série 6 champs")
    args = parser.parse_args()

    if args.simulate:
        run_simulation()
    else:
        run_serial(args.port, BAUD_RATE)
