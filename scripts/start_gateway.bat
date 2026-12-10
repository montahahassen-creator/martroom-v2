@echo off
cd /d "%~dp0..\gateway"

if not exist ".venv\Scripts\activate.bat" (
    echo Creation de l'environnement virtuel...
    python -m venv .venv
)

call .venv\Scripts\activate.bat
pip install -q pyserial requests
python arduino_reader.py %*
pause