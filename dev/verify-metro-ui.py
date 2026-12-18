"""Offline UI regressions. Run with Python Playwright, Chromium and the unpacked server path."""
import os
import subprocess
import sys
from pathlib import Path

from playwright.sync_api import sync_playwright


def render_page(server):
    # Render the original PHP template in isolation. No login, application config or
    # tenant database is needed and every network request is intercepted locally.
    view = subprocess.check_output(
        ['php', '-r', """
        function icon($name) { return ''; }
        function e($s) { return htmlspecialchars($s); }
        function url($s) { return $s; }
        function can($name) { return false; }
        $v=new class { public $title,$actions,$bodyClass; public function style($s){} public function script($s){} };
        $editable=false;
        require $argv[1];
        """, str(server / 'app/Views/metro/index.php')], text=True)
    assets = server / 'public/assets'
    css = '\n'.join((assets / path).read_text() for path in ['css/app.css', 'css/pages/metro.css'])
    js = '\n'.join((assets / path).read_text() for path in ['js/metro-model.js', 'js/metro.js'])
    fixture = """
        const frame = {start:0, end:3600, target:3600, zone:'UTC', ttl:600, stamp:'1970-01-01T01:00',
            live:false, sites:{}, devices:{}, events:[]};
        [null,1,2,2,1,5].forEach((parent,i)=>{
            const id=i+1, down=id>=2 && id<=4;
            const profiles=[{gateway:id, time:0, parent, source:id===1}];
            frame.sites[id]={id, name:['المركز','النخيل','الروضة','المدرسة','السوق','البلد'][i],
                devices:[id], profiles, subs:id===3 ? 48 : id===4 ? 36 : 0};
            frame.devices[id]={site:id, name:'Lab-'+id, metrics:[[3400+id,down ? 0 : 1,15]],
                outages:[], quality:[], power:[]};
        });
        window.fetch = path=>{
            if (path.startsWith('/metro/window')) return Promise.resolve(Response.json(frame));
            if (path==='/metro/capacity') return new Promise((_,reject)=>window.failLab=reject);
            throw new Error('Unexpected offline request');
        };
    """
    return ('<!doctype html><html lang="ar" dir="rtl"><meta charset="utf-8"><style>' + css +
            '</style><body class="metro-page">' + view + '<script>' + fixture + '</script><script>' +
            js + '</script></body></html>')


def check(value, name):
    if not value:
        raise AssertionError(name)
    print('PASS', name)


def verify(page, server):
    errors = []
    page.on('pageerror', lambda e: errors.append(str(e)))
    page.route('**/*', lambda r: r.abort())
    page.set_content(render_page(server))
    page.wait_for_selector('.mx-station.suspect', timeout=8000)
    check('84' in page.locator('#mx-detail').inner_text(), 'two affected branches in the rendered view')
    page.locator('#mx-lab').click()
    page.wait_for_function('typeof window.failLab==="function"')
    page.locator('#mx-watch').click()
    page.evaluate("async()=>{window.failLab(new Error('late')); await new Promise(requestAnimationFrame)}")
    check(page.locator('#mx-error').is_hidden() and page.locator('#mx-live').is_visible(),
          'a delayed error cannot replace the historical view')
    page.evaluate("window.dispatchEvent(new Event('beforeprint'))")
    page.emulate_media(media='print')
    page.set_viewport_size({'width': 794, 'height': 1123})
    page.evaluate('document.fonts.ready')
    check(page.evaluate("""()=>{
        const edges=[...document.querySelectorAll('#mx-grid path')];
        const boxes=Array.from(document.querySelectorAll('.mx-station'),e=>e.getBoundingClientRect());
        return edges.length===5 && edges.every(e=>{
            const start=e.getPointAtLength(0).matrixTransform(e.getScreenCTM());
            const end=e.getPointAtLength(e.getTotalLength()).matrixTransform(e.getScreenCTM());
            return boxes.some(b=>Math.abs(start.x-b.left-b.width/2)<2 && Math.abs(start.y-b.bottom)<2) &&
                   boxes.some(b=>Math.abs(end.x-b.left-b.width/2)<2 && Math.abs(end.y-b.top)<2);
        });
    }"""), 'all five printed connections meet station edges')
    page.emulate_media(media='screen')
    page.set_viewport_size({'width': 390, 'height': 844})
    page.evaluate("window.dispatchEvent(new Event('afterprint'))")
    check(not page.locator('#mx-grid.mx-paper').count() and
          page.evaluate('document.documentElement.scrollWidth<=innerWidth'), 'phone layout restored')
    check(not errors, 'no unhandled script errors')


if __name__ == '__main__':
    with sync_playwright() as playwright:
        browser = playwright.chromium.launch(executable_path=os.environ.get('CHROMIUM_PATH'))
        try:
            verify(browser.new_page(viewport={'width': 390, 'height': 844}), Path(sys.argv[1]))
        finally:
            browser.close()
