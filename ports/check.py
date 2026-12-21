from pathlib import Path
from zipfile import ZipFile
import json

root = Path(__file__).resolve().parents[1]
folder = root / "build/ports/1.21.11/build/libs"
jar = folder / "utya-client-0.1.0-preview.1+mc1.21.11.jar"
with ZipFile(jar) as z:
    assert z.testzip() is None
    meta = json.loads(z.read("fabric.mod.json"))
    assert meta["id"] == "utya" and meta["environment"] == "client"
    assert meta["depends"]["minecraft"] == "1.21.11"
    assert meta["depends"]["java"] == ">=21"
    assert "mixins" not in meta
    for entry in meta["entrypoints"]["client"]:
        data = z.read(entry.replace(".", "/") + ".class")
        assert b"net/minecraft/class_310" in data
    classes = [name for name in z.namelist() if name.endswith(".class")]
    for name in classes:
        data = z.read(name)
        assert int.from_bytes(data[6:8], "big") == 65, name
        assert b"GuiGraphicsExtractor" not in data, name
    for path in (root / "src/main/resources/assets/utya").rglob("*"):
        if path.is_file():
            assert z.read(path.relative_to(root / "src/main/resources").as_posix()) == path.read_bytes(), path
    print(jar.name, len(classes), "classes OK")
