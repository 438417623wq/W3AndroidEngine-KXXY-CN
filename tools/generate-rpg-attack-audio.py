"""Generate original air-swing effects; uses no game recordings or third-party samples."""
from pathlib import Path
import math
import random
import struct
import wave

RATE = 24000
DURATION = 0.24
OUTPUT = Path(__file__).resolve().parents[1] / 'core' / 'assets' / 'rpgAudio'
OUTPUT.mkdir(parents=True, exist_ok=True)

for kind, seed in [('swing', 71), ('heavy', 83), ('ranged', 97)]:
    rng = random.Random(seed)
    samples = []
    low = high = phase = 0.0
    for i in range(round(RATE * DURATION)):
        t = i / RATE
        p = t / DURATION
        noise = rng.uniform(-1, 1)
        cutoff = (1000 if kind == 'heavy' else 4200) * (1 - 0.75 * p)
        alpha = 1 - math.exp(-2 * math.pi * cutoff / RATE)
        low += alpha * (noise - low)
        high += 0.018 * (low - high)
        envelope = (1 - math.exp(-t / 0.004)) * math.exp(-t / 0.055) * (1 - p) ** 2
        value = (low - high) * envelope
        if kind == 'heavy':
            phase += 2 * math.pi * (130 - 70 * p) / RATE
            value += 0.10 * math.sin(phase) * envelope
        elif kind == 'ranged':
            phase += 2 * math.pi * (1500 - 1100 * p) / RATE
            value += 0.12 * math.sin(phase) * envelope * math.exp(-t / 0.025)
        samples.append(value)
    peak = max(abs(value) for value in samples)
    pcm = b''.join(struct.pack('<h', round(value / peak * 0.72 * 32767)) for value in samples)
    path = OUTPUT / f'attack-{kind}.wav'
    with wave.open(str(path), 'wb') as wav:
        wav.setnchannels(1)
        wav.setsampwidth(2)
        wav.setframerate(RATE)
        wav.writeframes(pcm)
    print(f'{path.name}: {len(samples)} samples, {DURATION}s, peak=0.72')
