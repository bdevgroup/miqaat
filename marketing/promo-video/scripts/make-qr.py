#!/usr/bin/env python3
# App Store QR for the social end card -> footage/qr-appstore.png
# Needs: pip install --user "qrcode[pil]"
import os
import qrcode
from qrcode.constants import ERROR_CORRECT_H

URL = "https://apps.apple.com/app/id6843912169"
OUT = os.path.join(os.path.dirname(__file__), "..", "footage", "qr-appstore.png")

qr = qrcode.QRCode(error_correction=ERROR_CORRECT_H, box_size=20, border=3)
qr.add_data(URL)
qr.make(fit=True)
img = qr.make_image(fill_color="#15110c", back_color="#f4efe4").convert("RGB")
img.save(OUT)
print("wrote", OUT, img.size)
