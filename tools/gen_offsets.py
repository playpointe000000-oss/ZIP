#!/usr/bin/env python3
import re, sys, pathlib

FIELDS = {
    "GAMEFACADE_CLASS": "GameFacade", "GAMEFACADE_INSTANCE": "GameFacade",
    "MATCH": "Match", "LOCAL_PLAYER": "LocalPlayer", "PLAYER_MANAGER": "PlayerManager",
    "PLAYER_LIST": "List<Player>", "CAMERA": "Camera", "VIEW_MATRIX": "Matrix4x4",
    "ENT_POSITION": "Position", "ENT_HEAD": "Head", "ENT_HEALTH": "Health",
    "ENT_TEAM": "Team", "ENT_NAME": "Name", "ENT_IS_DEAD": "IsDead",
}

src = pathlib.Path(sys.argv[1]).read_text(errors="ignore")
found = {}
for line in src.splitlines():
    m = re.search(r"public\s+[\w<>\[\].]+\s+(\w+);\s*//\s*0x([0-9A-Fa-f]+)", line)
    if not m: continue
    for k, pat in FIELDS.items():
        if k not in found and m.group(1) == pat:
            found[k] = m.group(2)

out = pathlib.Path("app/src/main/java/tn/cvix/menu/Offsets.kt")
txt = out.read_text()
for k, off in found.items():
    txt = re.sub(rf"(const val {k}\s*=\s*)0x0L", rf"\g<1>0x{off}L", txt)
out.write_text(txt)
print(f"[+] {len(found)}/{len(FIELDS)}")
