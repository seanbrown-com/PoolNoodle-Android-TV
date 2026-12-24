"""Check sign-in with a TV remote only. Never read out credentials or submit the form."""
import os
import re
import subprocess
import time
import xml.etree.ElementTree as ET


def run_device(*args):
    return subprocess.check_output(
        ["adb", "-s", os.environ["ANDROID_SERIAL"], "exec-out", *args], timeout=90
    )


def keyboard_visible():
    state = run_device("dumpsys", "input_method")
    match = re.search(rb"mInputShown=(true|false)", state)
    if not match:
        raise RuntimeError("Cannot determine the TV keyboard state.")
    return match[1] == b"true"


def press(key):
    run_device("input", "keyevent", "KEYCODE_" + key)


def expect_focus(name):
    # Fire TV may still be rebuilding its UI tree after the keyboard closes.
    for _ in range(3):
        xml = run_device("uiautomator", "dump", "/dev/tty")
        if b"</hierarchy>" in xml:
            break
    else:
        raise RuntimeError("The TV did not return a UI hierarchy.")
    root = ET.fromstring(xml[:xml.index(b"</hierarchy>") + len(b"</hierarchy>")])
    focused = [
        n.get("resource-id") for n in root.iter("node")
        if n.get("focused") == "true" and n.get("resource-id", "").startswith("login_")
    ]
    if focused != ["login_" + name] or keyboard_visible():
        raise AssertionError(f"Expected {name} with the keyboard closed. Focused controls: {focused}")
    print(f"Focused {name} with keyboard closed", flush=True)


def check_editor(name):
    expect_focus(name)
    press("DPAD_CENTER")
    deadline = time.monotonic() + 25
    while not keyboard_visible():
        if time.monotonic() >= deadline:
            raise AssertionError(f"Select did not open the keyboard for {name}")
        time.sleep(0.2)
    press("BACK")
    expect_focus(name)


def main():
    if keyboard_visible():
        raise AssertionError("Expected the signed-out form with no keyboard on launch.")
    # Start at the URL on both blank servers and prefilled emulator hosts.
    press("DPAD_UP")
    check_editor("Uri")
    for name in ("Email", "Password"):
        press("DPAD_DOWN")
        check_editor(name)
    for key, name in [
        ("DOWN", "submit"), ("RIGHT", "other"), ("UP", "Password"),
        ("UP", "Email"), ("UP", "Uri"),
    ]:
        press("DPAD_" + key)
        expect_focus(name)


if __name__ == "__main__":
    main()
