"""Merge just the industrial lamp into a local CCRC distribution."""
import argparse
import json
from pathlib import Path
from zipfile import ZipFile, ZIP_DEFLATED

ROOT = Path(__file__).resolve().parents[1]
PATCH = ROOT / "build/libs/lamp.jar"
LANG = {"assets/cc_rc/lang/" + lang + ".json" for lang in ("zh_cn", "en_us")}


def assemble(base):
    output = ROOT / "build" / (base.stem + "-lamp.jar")
    pending = output.with_suffix(".tmp")
    with ZipFile(base) as old, ZipFile(PATCH) as patch:
        if b"cc_rc" not in old.read("META-INF/mods.toml"):
            raise ValueError("Expected a CCRC base")
        updates = {}
        for name in patch.namelist():
            if name.endswith("/") or name.startswith("META-INF/"):
                continue
            if name not in LANG and not name.startswith((
                "com/cc_rc/lighting/TripleLamp", "assets/cc_rc/blockstates/triple_lamp",
                "assets/cc_rc/models/block/triple_lamp", "assets/cc_rc/models/item/triple_lamp",
                "assets/cc_rc/textures/block/triple_lamp/", "data/cc_rc/loot_tables/blocks/triple_lamp"
            )):
                raise ValueError("Unexpected patch entry " + name)
            data = patch.read(name)
            if name in LANG:
                translations = json.loads(old.read(name))
                translations.update(json.loads(data))
                data = json.dumps(translations, ensure_ascii=False, indent=2).encode()
            elif name in old.namelist():
                raise ValueError("Already present in base: " + name)
            updates[name] = data
        required = LANG | {"com/cc_rc/lighting/TripleLamp.class",
                           "assets/cc_rc/blockstates/triple_lamp.json",
                           "assets/cc_rc/blockstates/triple_lamp_ray.json"}
        if not required <= updates.keys():
            raise ValueError("Incomplete lamp build")
        with ZipFile(pending, "w", ZIP_DEFLATED, compresslevel=2) as out:
            for name in old.namelist():
                if name not in updates:
                    out.writestr(name, old.read(name))
            for name, data in updates.items():
                out.writestr(name, data)
        with ZipFile(pending) as out:
            if out.testzip() or set(out.namelist()) != set(old.namelist()) | updates.keys():
                raise ValueError("Incomplete archive")
            for name in out.namelist():
                if out.read(name) != (updates[name] if name in updates else old.read(name)):
                    raise ValueError("Mismatch: " + name)
    pending.replace(output)
    print(output)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("base", type=Path, help="Local unmodified CCRC jar")
    assemble(parser.parse_args().base)
