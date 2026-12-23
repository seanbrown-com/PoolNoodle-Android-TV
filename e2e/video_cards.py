"""Check the first full row of known-duration videos on a signed-in PoolNoodle TV."""
import os
import re
import subprocess
import xml.etree.ElementTree as ET


def bounds(node):
    return tuple(map(int, re.findall(r"\d+", node.attrib["bounds"])))


def main():
    data = subprocess.check_output(
        ["adb", "-s", os.environ["ANDROID_SERIAL"], "exec-out", "uiautomator", "dump", "/dev/tty"],
        timeout=45,
    )
    tree = ET.fromstring(data[:data.index(b"</hierarchy>") + len(b"</hierarchy>")])
    cards = [
        n for n in tree.iter("node")
        if n.get("resource-id", "").startswith(("asset_tile_", "photo_search_result_"))
    ]
    if not cards:
        raise RuntimeError("Open a video grid at the top of the page before running the check.")
    top = bounds(cards[0])[1]
    tested = 0
    for card in cards:
        if abs(bounds(card)[1] - top) > 10:
            continue
        frame = next((n for n in card.iter() if n.get("resource-id", "").startswith("video_frame_")), None)
        if frame is None:
            raise AssertionError("The row has a tile without a recording frame.")
        x, y, right, bottom = bounds(frame)
        if abs((right - x) / (bottom - y) - 16 / 9) > 0.04:
            raise AssertionError("Expected a 16:9 preview. Check for a partially scrolled row.")
        texts = [n for n in card.iter("node") if n.get("text")]
        if not any(re.fullmatch(r"(?:\d+:)?\d+:\d\d", n.get("text"))
                   and y <= bounds(n)[1] < bottom for n in texts):
            raise AssertionError("No duration in the preview. Check the recording's metadata.")
        if not any(bounds(n)[1] >= bottom for n in texts):
            raise AssertionError("Expected a caption below the preview.")
        tested += 1
    print(f"Verified {tested} rectangular previews with duration badges and captions below.")


if __name__ == "__main__":
    main()
