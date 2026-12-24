import array
import json
import math
from pathlib import Path
import subprocess

assets = Path(__file__).resolve().parents[1] / "src/main/resources/assets/utya"
rate = 48000
sounds = {"quack": {"sounds": ["utya:quack"]},
          "drone": {"sounds": [{"name": "minecraft:entity.bee.loop_aggressive", "type": "event"}]}}


def render(name, duration, notes):
    samples = array.array("f", [0]) * round(rate * duration)
    for start, hz, decay, gain, bend in notes:
        offset = round(start * rate)
        for i in range(offset, len(samples)):
            t = (i - offset) / rate
            phase = hz * t + bend * 0.024 * (1 - math.exp(-t / 0.024))
            env = (1 - math.exp(-t / 0.002)) * math.exp(-t / decay)
            samples[i] += gain * env * math.sin(math.tau * phase)
    peak = max(map(abs, samples))
    for i, value in enumerate(samples):
        samples[i] = value * min(1, (len(samples) - i) / 960) * 0.55 / peak
    path = assets / "sounds" / (name + ".ogg")
    subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-f", "f32le", "-ar", str(rate),
                    "-ac", "1", "-i", "-", "-c:a", "libvorbis", "-q:a", "6", str(path)],
                   input=samples.tobytes(), check=True)
    sounds[name] = {"sounds": ["utya:" + name]}


render("drop", 0.18, [(0, 980, 0.036, 1, -670), (0, 1960, 0.015, 0.17, -1340)])
render("crystal", 0.38, [(0, 1318.51, 0.08, 1, 0), (0, 3572, 0.026, 0.18, 0),
                         (0.024, 1975.53, 0.064, 0.52, 0)])
render("chord", 0.32, [(i * 0.014, f, 0.07, 1, 0) for i, f in enumerate((523.25, 659.25, 784))])
for name, first, last in [("switch_on", 587, 880), ("switch_off", 880, 587)]:
    render(name, 0.15, [(0, first, 0.017, 0.8, 50), (0.038, last, 0.024, 1, 20)])

(assets / "sounds.json").write_text(json.dumps(sounds, indent=2) + "\n")
