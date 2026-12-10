import unittest
from arduino_reader import parse_measurement


class TestGatewayParser(unittest.TestCase):
    def test_valid_6_field_frames(self):
        t1 = parse_measurement("23.40,48.00,120,0,0,0")
        self.assertEqual(t1, {
            "temperature": 23.40,
            "humidity": 48.00,
            "smoke": 120,
            "danger": False,
            "doorOpen": False,
            "alarmMuted": False,
        })

        t3 = parse_measurement("36.50,48.00,450,1,1,1")
        self.assertEqual(t3, {
            "temperature": 36.50,
            "humidity": 48.00,
            "smoke": 450,
            "danger": True,
            "doorOpen": True,
            "alarmMuted": True,
        })

    def test_invalid_frames_rejected(self):
        self.assertIsNone(parse_measurement("23.4,48.0,120,0"))
        self.assertIsNone(parse_measurement("SMARTROOM_V2_READY"))
        self.assertIsNone(parse_measurement("200.0,50.0,100,0,0,0"))
        self.assertIsNone(parse_measurement("24.0,50.0,2000,0,0,0"))


if __name__ == "__main__":
    unittest.main()
