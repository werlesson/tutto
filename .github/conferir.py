"""Mostra no log as falhas dos testes e as fotos das telas (JPEG reduzido, em base64)."""
import base64, glob, io, os, re
import xml.etree.ElementTree as ET
from PIL import Image

for f in sorted(glob.glob("app/build/test-results/testDebugUnitTest/*.xml")):
    for case in ET.parse(f).getroot().iter("testcase"):
        for bad in case.findall("failure"):
            text = (bad.text or bad.get("message") or "")
            print("FALHA|" + case.get("classname").split(".")[-1] + "." + case.get("name"))
            print("\n".join("  " + l[:300] for l in text.splitlines()[:60]))

MOSTRAR = re.compile(r"-tv-pt|^guide-tv-fr\.|^sport-hub-(match|standings)\.")
for f in sorted(glob.glob("app/build/outputs/**/*.png", recursive=True)):
    if not MOSTRAR.search(os.path.basename(f)):
        continue
    im = Image.open(f).convert("RGB").resize((1280, 720), Image.LANCZOS)
    buf = io.BytesIO(); im.save(buf, "JPEG", quality=80)
    data = base64.b64encode(buf.getvalue()).decode()
    name = os.path.basename(f)
    for i in range(0, len(data), 4000):
        print(f"FOTO|{name}|{i // 4000}|{data[i:i + 4000]}")
