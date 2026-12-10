# SMARTROOM v2.0 — Système Intelligent de Surveillance et d'Évacuation Automatique

Prototype IoT complet : Arduino UNO (DHT11, MQ-2, LED, Buzzer actif, Bouton d'acquittement D4, Servomoteur porte D9) + Gateway Python + Backend Spring Boot + PostgreSQL + IA Isolation Forest (FastAPI) + Interface Web Épurée.

## 1. Architecture
- **Arduino UNO (`hardware/SmartRoom/SmartRoom.ino`)** : lit DHT11 et MQ-2 toutes les 2 s, détecte le bouton d'acquittement en temps réel (< 50 ms), ouvre la porte à 90° en cas de danger, et émet 6 champs CSV (`temperature,humidity,smoke,danger,doorOpen,alarmMuted`).
- **Gateway Python (`gateway/arduino_reader.py`)** : lit le port COM série et envoie les mesures en HTTP POST vers Spring Boot (`/api/measurements`).
- **Backend Spring Boot (`backend/`)** : port `8080`, persiste les mesures et alertes sans doublons dans PostgreSQL (`smartroom`), interroge l'IA.
- **IA FastAPI (`ai/`)** : port `8001`, modèle `IsolationForest` (`smartroom_model.pkl`).
- **Frontend Épuré (`frontend/`)** : port `5500`, 4 blocs lisibles (bandeau d'état unique, 4 indicateurs dont état de la porte, graphique linéaire sur 20 mesures, 5 dernières alertes).

## 2. Câblage Arduino UNO
| Composant | Broche composant | Broche Arduino | Remarques |
|---|---|---|---|
| DHT11 | VCC / DATA / GND | 5V / D2 / GND | Pull-up 4,7–10 kΩ si nu |
| MQ-2 | VCC / GND / AO | 5V / GND / A0 | Préchauffage 1–2 min |
| Bouton d'acquittement | Borne 1 / Borne 2 | D4 / GND | `INPUT_PULLUP` (actif à `LOW`) |
| LED rouge | Anode / Cathode | D7 (220–330 Ω) / GND | S'éteint à l'acquittement |
| Buzzer actif | + / - | D8 / GND | S'éteint à l'acquittement |
| Servomoteur porte | Signal / VCC / GND | D9 (PWM) / 5V / GND | 0° fermée / 90° ouverte |

## 3. Procédure de lancement (Windows)
1. **PostgreSQL** : vérifier le service sur le port `5432` et la base `smartroom`.
2. **IA FastAPI** :
   ```powershell
   cd ai
   .venv\Scripts\activate
   python train_model.py
   uvicorn ai_api:app --host 127.0.0.1 --port 8001
   ```
3. **Backend Spring Boot** :
   ```powershell
   cd backend
   mvn spring-boot:run
   ```
4. **Arduino UNO** : téléverser `hardware/SmartRoom/SmartRoom.ino`, puis **fermer le Serial Monitor**.
5. **Gateway Python** :
   ```powershell
   cd gateway
   .venv\Scripts\activate
   python arduino_reader.py
   ```
   *(Sans Arduino connecté, tester avec `python arduino_reader.py --simulate`)*
6. **Frontend Chrome** :
   ```powershell
   cd frontend
   python -m http.server 5500
   ```
   Ouvrir dans Google Chrome : http://localhost:5500
