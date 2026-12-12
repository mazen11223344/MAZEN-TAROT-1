import os, time, urllib.request
MAJ = ["Fool", "Magician", "High_Priestess", "Empress", "Emperor", "Hierophant", "Lovers", "Chariot", "Strength",
       "Hermit", "Wheel_of_Fortune", "Justice", "Hanged_Man", "Death", "Temperance", "Devil", "Tower", "Star",
       "Moon", "Sun", "Judgement", "World"]
FILES = [f"RWS_Tarot_{i:02d}_{n}.jpg" for i, n in enumerate(MAJ)]
FILES += [f"{s}{i:02d}.jpg" for s in ("Wands", "Cups", "Swords", "Pents") for i in range(1, 15)]
FILES[22 + 8] = "Tarot_Nine_of_Wands.jpg"


out = "app/src/main/assets/cards"
os.makedirs(out, exist_ok=True)
for i, name in enumerate(FILES):
    path = f"{out}/{i}.jpg"
    if os.path.exists(path): continue
    url = "https://commons.wikimedia.org/wiki/Special:FilePath/" + name + "?width=960"
    for attempt in range(8):
        try:
            req = urllib.request.Request(url, headers={"User-Agent": "TarotAI-build/1.0 (personal app build)"})
            data = urllib.request.urlopen(req, timeout=60).read()
            open(path, "wb").write(data); print(i, name); break
        except Exception as e:
            print("retry", name, e); time.sleep(10 * (attempt + 1))
    else:
        raise SystemExit("failed: " + name)
    time.sleep(1.5)
