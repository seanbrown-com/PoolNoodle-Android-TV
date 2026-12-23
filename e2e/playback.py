"""D-pad smoke tests. Use a visible grid in the signed-in English-language TV app."""
import argparse
import os
import re
import subprocess
import time
import xml.etree.ElementTree as ET


def adb(*args):
    return subprocess.check_output(["adb", "-s", os.environ["ANDROID_SERIAL"], *args], timeout=60)


def screen():
    # During a player transition UIAutomator can briefly report a null root.
    for _ in range(3):
        data = adb("exec-out", "uiautomator", "dump", "/dev/tty")
        tree, closing, _ = data.partition(b"</hierarchy>")
        if closing:
            return list(ET.fromstring(tree + closing).iter("node"))
        time.sleep(0.5)
    raise AssertionError("No UI hierarchy from the TV emulator")


def tag(node):
    return node.get("resource-id", "").split("/")[-1]


def focused(nodes):
    return next((tag(n) for n in nodes if n.get("focused") == "true"), "")


def press(*keys):
    adb("shell", "input", "keyevent", *["KEYCODE_" + key for key in keys])


def wait_for(condition, timeout=35):
    until = time.monotonic() + timeout
    while time.monotonic() < until:
        nodes = screen()
        if condition(nodes):
            return nodes
        time.sleep(0.3)
    raise AssertionError("TV did not reach the expected state")


def controls(nodes):
    return any(tag(n) == "slider_ctrl_autoplay" for n in nodes)


def counter(nodes):
    for node in nodes:
        match = re.fullmatch(r"(\d+)\s*/\s*(\d+)", node.get("text", "").strip())
        if match:
            return tuple(map(int, match.groups()))
    return None


def move_to(name):
    for _ in range(12):
        nodes = screen()
        if focused(nodes) == "slider_ctrl_" + name:
            return nodes
        assert controls(nodes), "Lost the player controls"
        press("DPAD_RIGHT")
    raise AssertionError("Control unreachable")


def run(advance):
    grid = screen()
    selected = focused(grid)
    assert selected.startswith(("asset_tile_", "photo_search_result_")), "Focus a video first"
    cards = [tag(n) for n in grid if tag(n).startswith(("asset_tile_", "photo_search_result_"))]
    expected = cards[cards.index(selected) + 1] if advance else selected
    press("DPAD_CENTER")
    # Pause so the changing seek bar does not keep UIAutomator waiting for idle.
    time.sleep(5)
    if not advance:
        initial = screen()
        assert not controls(initial) and not counter(initial), "Unexpected transport or metadata"
    press("DPAD_CENTER")
    time.sleep(1)
    press("DPAD_CENTER")
    nodes = wait_for(controls)
    ids = [tag(n) for n in nodes if tag(n).startswith("slider_ctrl_")]
    assert "slider_ctrl_external" not in ids
    assert ids.index("slider_ctrl_autoplay") == ids.index("slider_ctrl_shuffle") + 1
    assert ids.index("slider_ctrl_hide") == ids.index("slider_ctrl_favorite") + 1
    assert "slider_ctrl_play" in focused(nodes)
    if advance:
        before = counter(nodes)
        assert before, "Enable the item counter in the overlay settings for this check"
        distance = ids.index("slider_ctrl_autoplay") - ids.index(focused(nodes))
        press(*(["DPAD_RIGHT"] * distance))
        assert focused(screen()) == "slider_ctrl_autoplay"
        press("DPAD_CENTER")
        enabled = screen()
        assert any(n.get("content-desc") == "Autoplay on" for n in enabled)
        press(*(["DPAD_LEFT"] * distance))
        assert focused(screen()) == "slider_ctrl_play_pause"
        tile = next(n for n in grid if tag(n) == selected)
        duration = next(n.get("text") for n in tile.iter()
                        if re.fullmatch(r"\d+:\d+(?::\d+)?", n.get("text", "")))
        seconds = 0
        for component in duration.split(":"):
            seconds = seconds * 60 + int(component)
        press("DPAD_CENTER")
        time.sleep(seconds + 3)
        press("DPAD_CENTER")
        wait_for(lambda n: counter(n) == (before[0] + 1, before[1]))
    else:
        time.sleep(7)
        assert controls(screen()), "Controls timed out"
        move_to("shuffle")
        press("DPAD_CENTER")
        assert any(n.get("content-desc") == "Shuffle on" for n in screen())
        press("DPAD_RIGHT", "DPAD_CENTER")
        assert any(n.get("content-desc") == "Autoplay on" for n in screen())
        press("DPAD_CENTER")
        move_to("hide")
        press("DPAD_CENTER")
        wait_for(lambda nodes: any(n.get("text") == "Hide this video?" for n in nodes))
        press("BACK")
        wait_for(controls)
    press("BACK")
    closed = screen()
    assert not controls(closed) and not counter(closed)
    assert focused(closed) not in cards, "First Back exited playback"
    press("BACK")
    wait_for(lambda nodes: focused(nodes) == expected)
    print("Verified automatic advance and final focus." if advance else "Verified controls, Hide cancellation and focus.")


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--advance", action="store_true")
    run(parser.parse_args().advance)
