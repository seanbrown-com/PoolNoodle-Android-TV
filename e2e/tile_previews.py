"""Read-only smoke test for a signed-in TV with two adjacent, moving videos.

Focus the left video of a pair on Timeline or a Home videos grid and run
python3 e2e/tile_previews.py with ANDROID_SERIAL set. The test presses Right.
It compares only the interiors of the pictures and saves no frames or UI dumps.
"""
import os
import re
import struct
import subprocess
import time
import xml.etree.ElementTree as ET


def adb(*args):
    return subprocess.check_output(
        ["adb", "-s", os.environ["ANDROID_SERIAL"], *args], timeout=45,
    )


def visible_tiles():
    dump = adb("exec-out", "uiautomator", "dump", "/dev/tty")
    tree = ET.fromstring(dump[:dump.index(b"</hierarchy>") + len(b"</hierarchy>")])
    tiles = {}
    focus = None
    for node in tree.iter("node"):
        tag = node.get("resource-id", "")
        if not node.get("package", "").startswith("nl.giejay.android.tv.immich"):
            continue
        if not tag.startswith(("asset_tile_", "photo_search_result_")):
            continue
        tiles[tag] = tuple(map(int, re.findall(r"\d+", node.get("bounds"))))
        if node.get("focused") == "true":
            focus = tag
    if focus is None:
        raise RuntimeError("Focus a PoolNoodle video with another video to its right.")
    return focus, tiles


def sample(bounds):
    pixels = adb("exec-out", "screencap")
    width, height, fmt = struct.unpack_from("<III", pixels)
    header = len(pixels) - width * height * 4
    if header not in (12, 16) or fmt not in (1, 2):
        raise RuntimeError("Use a TV emulator with an RGBA or RGBX display.")

    def picture(rect):
        left, top, right, bottom = rect
        # Omit borders, duration, and all caption text under the poster.
        return bytes(
            pixels[header + 4 * (y * width + x) + 1]
            for y in range(top + (bottom - top) // 8, top + (bottom - top) // 2, 3)
            for x in range(left + (right - left) // 6, right - (right - left) // 6, 3)
        )

    return [picture(rect) for rect in bounds]


def check(active, still):
    time.sleep(1)
    frames = []
    for _ in range(4):
        frames.append(sample([active, still]))
        time.sleep(0.4)
    moving, idle = (len(set(values)) for values in zip(*frames))
    if moving < 3 or idle != 1:
        raise AssertionError(f"Distinct pictures on focused tile {moving}, adjacent tile {idle}")


def main():
    first, tiles = visible_tiles()
    x, y, _, _ = tiles[first]
    right = min(
        (key for key, rect in tiles.items() if rect[0] > x and abs(rect[1] - y) < 12),
        key=lambda key: tiles[key][0],
    )
    check(tiles[first], tiles[right])
    adb("shell", "input", "keyevent", "KEYCODE_DPAD_RIGHT")
    time.sleep(1.5)
    second, tiles = visible_tiles()
    if second != right:
        raise AssertionError("Right did not move to the adjacent video.")
    check(tiles[second], tiles[first])
    print("Both videos played on focus. The unfocused tile stayed still.")


if __name__ == "__main__":
    main()
