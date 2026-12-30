"""Drives the installed app on an emulator and saves screenshots."""
import re, subprocess, sys, time, os, xml.etree.ElementTree as ET
PKG = 'io.github.zmkraus32.huntmap'
os.makedirs('shots', exist_ok=True)
fails, n = [], 0
def adb(*a, b=False):
    r = subprocess.run(['adb', *a], capture_output=True, timeout=180)
    return r.stdout if b else r.stdout.decode(errors='replace')
def shot(name):
    global n; n += 1
    open(f'shots/{n:02d}-{name}.png', 'wb').write(adb('exec-out', 'screencap', '-p', b=True))
def nodes():
    for _ in range(4):
        adb('shell', 'uiautomator', 'dump', '/sdcard/ui.xml'); x = adb('shell', 'cat', '/sdcard/ui.xml')
        try: return list(ET.fromstring(x[x.index('<?xml'):]).iter('node'))
        except Exception: time.sleep(2)
    return []
def find(rx, wait=20):
    end = time.time() + wait
    while time.time() < end:
        for k in nodes():
            if re.search(rx, k.get('text') or '') or re.search(rx, k.get('content-desc') or ''):
                b = list(map(int, re.findall(r'\d+', k.get('bounds'))))
                if b[2] > b[0] and b[3] > b[1]: return b
        time.sleep(1)
def tap(rx, wait=20):
    b = find(rx, wait)
    if b: adb('shell', 'input', 'tap', str((b[0]+b[2])//2), str((b[1]+b[3])//2)); time.sleep(2)
    return bool(b)
def check(name, ok):
    print(('PASS ' if ok else 'FAIL ') + name, flush=True)
    if not ok: fails.append(name); print('   on screen:', [t for k in nodes() if (t := k.get('text') or k.get('content-desc'))][-45:])
def listed(rx, wait):
    end = time.time() + wait
    while time.time() < end:
        if any(re.search(rx, k.get('text') or '') for k in nodes()): return True
        time.sleep(1)
    return False
def front(): return next((l.strip() for l in adb('shell', 'dumpsys', 'activity', 'activities').splitlines() if 'ResumedActivity' in l), '')
def start(): adb('shell', 'am', 'start', '-n', PKG + '/.MainActivity'); time.sleep(10)

def install(apk, *a): x = adb('install', *a, apk); print(apk, x.strip()[-200:]); return 'Success' in x
if os.path.exists('old.apk'):  # update an app signed with the first key, and keep its pins
    check('older app installs', install('old.apk')); start(); find('^Species$', 60); time.sleep(8)
    tap('^Saved$'); tap('^Drop a pin$'); w = list(map(int, re.findall(r'\d+', adb('shell', 'wm', 'size'))))[-2:]
    adb('shell', 'input', 'tap', str(w[0]//2), str(w[1]//2)); time.sleep(2); check('older app saves a pin', tap('^Save pin$')); time.sleep(3)
    adb('shell', 'am', 'force-stop', PKG); check('update installs over the older app', install('hunt-map.apk', '-r'))
    start(); find('^Species$', 60); check('pin survives the update', tap('^Saved$') and bool(find('^1 pin$', 10))); shot('updated')
    check('older app cannot replace the new one', not install('old.apk', '-r', '-d')); adb('uninstall', PKG)
check('app installs', install('hunt-map.apk'))
adb('emu', 'geo', 'fix', '-80.47', '40.60'); adb('logcat', '-c')
start(); check('map opens', bool(find('^Species$', 60))); time.sleep(12); shot('open')
check('pheasant tab', tap('^Species$') and bool(find('Pennsylvania: '))); time.sleep(2); shot('pheasants')
check('trout tab', tap('^Trout$') and bool(find('Extended season|Trout season|Stocked waters', 15))); shot('trout')
z = list(map(int, re.findall(r'\d+', adb('shell', 'wm', 'size'))))[-2:]; adb('shell', 'input', 'swipe', str(z[0]//2), str(z[1]*8//10), str(z[0]//2), str(z[1]*5//10), '300')
check('trout streams load', listed('1,[0-9]{3} waters', 60)); shot('trout-streams'); tap('^Species$'); tap('^Species$')
tap('^Pheasants$')
adb('shell', 'input', 'keyevent', '4'); time.sleep(2)
check('back closes the panel and stays in the app', PKG in front() and not find('Pennsylvania: ', 3))
tap('Show my location'); check('asks for location', bool(find('While using|location', 15))); shot('ask-location')
tap('While using')
for _ in range(4): adb('emu', 'geo', 'fix', '-80.47', '40.60'); time.sleep(3)
check('location works', bool(find('from here|away|You are here', 60))); shot('located')
tap('^Saved$'); tap('^Drop a pin$'); w = list(map(int, re.findall(r'\d+', adb('shell', 'wm', 'size'))))[-2:]
adb('shell', 'input', 'tap', str(w[0]//2), str(w[1]//2)); time.sleep(2); shot('new-pin')
check('pin saves', tap('^Save pin$')); time.sleep(1)
tap('^Saved$'); tap('Export GPX'); time.sleep(3); shot('export')
f = adb('shell', 'cat', '/sdcard/Download/hunt-pins.gpx'); check('pin backup lands in Downloads', '<wpt' in f)
tap('Import GPX'); time.sleep(3); check('import opens the file picker', PKG not in front()); shot('import'); adb('shell', 'input', 'keyevent', '4'); time.sleep(2)
tap('^Rules$'); tap('Seasons, licenses and area maps'); time.sleep(4); check('links open outside the app', PKG not in front()); shot('link')
start(); check('returning keeps the app open', PKG in front())
adb('shell', 'input', 'keyevent', '4'); time.sleep(1)
tap('^Land, town or address$|^Search land by name') or adb('shell', 'input', 'tap', str(w[0]*4//10), '290'); adb('shell', 'input', 'text', '173'); time.sleep(3)
tap('State Game Lands 173.*acres'); adb('shell', 'input', 'keyevent', '111') if not find('Save offline', 8) else None
check('save form opens', tap('Save offline') and bool(find('^Save for offline$'))); shot('save-form')
sw = lambda: adb('shell', 'input', 'swipe', str(w[0]//2), str(w[1]*8//10), str(w[0]//2), str(w[1]*5//10), '300')
sw(); time.sleep(1); shot('save-form-end'); tap('^Save map$'); time.sleep(6); shot('saving')
end = time.time() + 420; ok = None
while time.time() < end and not ok: ok = find('Saved [A-Z][a-z]+ [0-9]+, 20', 5); 
sw(); time.sleep(1); check('hunting area saves', bool(ok)); print('    save status:', [t for k in nodes() if re.search('Saving|Getting ready|Saved|finished', t := k.get('text') or '')]); shot('saved'); print('   ', [t for k in nodes() if (t := k.get('text') or '') and ('MB' in t or 'Missing' in t)])
adb('shell', 'svc', 'wifi', 'disable'); adb('shell', 'svc', 'data', 'disable'); check('app notices lost signal', bool(find('No signal, using saved maps', 25)))
adb('shell', 'am', 'force-stop', PKG); adb('shell', 'svc', 'wifi', 'disable'); adb('shell', 'svc', 'data', 'disable'); time.sleep(4)
start(); time.sleep(10); check('opens with no signal', bool(find('^Species$', 40))); shot('offline'); tap('^Layers$'); tap('^Offline maps'); sw(); time.sleep(1); tap('State Game Lands 173'); time.sleep(4); check('saved map opens with no signal', bool(find('No signal, using saved maps'))); shot('offline-map'); [adb('shell', 'input', 'tap', str(w[0]//2), str(w[1]*4//10)) for _ in range(2)]; time.sleep(5); shot('offline-zoom')
check('pin still there', tap('^Saved$') and bool(find('^1 pin$', 10)))
adb('shell', 'svc', 'wifi', 'enable'); adb('shell', 'svc', 'data', 'enable')
crash = [l for l in adb('logcat', '-d', '-b', 'crash').splitlines() if PKG in l]; check('no crashes', not crash); print('\n'.join(crash[:20]))
sys.exit(1 if fails else 0)
