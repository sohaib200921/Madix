"""Standalone test for the bundled paths demo. Uses no accounts or network."""
import os
import sys
from pathlib import Path

from playwright.sync_api import sync_playwright


def check(condition, message):
    if not condition:
        raise AssertionError(message)
    print("PASS", message)


def verify(page, path):
    errors, requests = [], []
    page.on("pageerror", lambda e: errors.append(str(e)))
    page.on("request", lambda r: requests.append(r.url.split(":")[0]))
    page.route("**/*", lambda r: r.abort())
    page.emulate_media(reduced_motion="reduce")
    page.set_content(path.read_text(encoding="utf-8"))
    page.wait_for_selector(".mx-station.suspect")
    page.locator("#mx-depth").tap()
    page.wait_for_selector("#mx-canvas")
    telemetry = page.locator("#mx-telemetry")
    check("10.7" in telemetry.inner_text(), "initial tower voltage")
    check(page.locator("#mx-motion").get_attribute("aria-pressed") == "false",
          "motion respects the reduced motion preference")
    canvas = page.locator("#mx-canvas")
    canvas.scroll_into_view_if_needed()
    page.wait_for_timeout(300)
    before = canvas.evaluate("e => e.toDataURL()")
    canvas.press("ArrowLeft")
    page.wait_for_timeout(250)
    check(before != canvas.evaluate("e => e.toDataURL()"), "keyboard rotates the scene")
    page.locator("#mx-home").tap()
    page.locator("#mx-select").select_option("5")
    check("180" in telemetry.inner_text(), "unaffected branch shows measured traffic")
    page.locator("#mx-select").select_option("2")
    slider = page.locator("#mx-range")
    slider.evaluate("e=>{e.value=1440;e.dispatchEvent(new Event('input'))}")
    page.wait_for_timeout(100)
    check("-64" in telemetry.inner_text(), "signal at 19:09")
    slider.press("Home")
    page.wait_for_timeout(180)
    check("12.8" in telemetry.inner_text(), "earlier scene updates readings")
    page.locator("#mx-depth").tap()
    check(page.locator(".mx-station.up").count() == 6, "six stations before the outage")
    for width in (320, 568, 768, 1366):
        page.set_viewport_size({"width": width, "height": 380 if width == 568 else 850})
        page.wait_for_timeout(100)
        check(page.evaluate("document.documentElement.scrollWidth <= innerWidth"),
              f"demo fits width {width}")
    check(not errors, f"no script errors {errors}")
    check(not set(requests).difference({"data", "blob"}), "no external requests")


if __name__ == "__main__":
    with sync_playwright() as pw:
        browser = pw.chromium.launch(executable_path=os.getenv("CHROMIUM_PATH"))
        try:
            verify(browser.new_page(viewport={"width": 390, "height": 844}, has_touch=True),
                   Path(sys.argv[1]))
        finally:
            browser.close()
