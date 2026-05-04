import firebase_admin
from firebase_admin import credentials, db
import sys

try:
    key_path = r"c:\Users\KISHAN CHAUHAN\OneDrive\Desktop\gst-server\key.json"
    cred = credentials.Certificate(key_path)
    firebase_admin.initialize_app(cred, {
        "databaseURL": "https://smart-gst-compliance-ae82d-default-rtdb.firebaseio.com"
    })
    
    ref = db.reference("GST_HISTORY")
    data = ref.get()
    print("SUCCESS: ", data)
except Exception as e:
    print("ERROR:", repr(e))
