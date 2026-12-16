"""جهاز MikroTik وهمي للاختبار المحلي: يتكلم بروتوكول RouterOS API (كلمات بطول مرمّز) ويحفظ القوائم في الذاكرة."""
import json
import os
import socketserver
import threading
import time
import random
import re

# جودة الروابط: قيم يغيّرها الاختبار أثناء التشغيل، مثل {"ping": {"10.5.50.250": {"rtt": 80, "loss": 40}}, "signal": {"74:4D:28:00:00:01": -84}}
LINKS = os.environ.get('ROS_MOCK_LINKS', '/srv/madix-dev/ros_mock_links.json')


def link_overrides():
    try:
        with open(LINKS, encoding='utf-8') as f:
            data = json.load(f)
        return data if isinstance(data, dict) else {}
    except (OSError, ValueError):
        return {}

LOCK = threading.Lock()
NEXT = [100]


def nid():
    NEXT[0] += 1
    return '*%X' % NEXT[0]


def rows(*items):
    out = []
    for it in items:
        r = {'.id': nid()}
        r.update({k: str(v) for k, v in it.items()})
        out.append(r)
    return out


DB = {
    '/system/resource': [{
        'uptime': '3d4h12m5s', 'version': '7.15.3 (stable)', 'cpu-load': '17', 'cpu-count': '4',
        'total-memory': '1073741824', 'free-memory': '612368384', 'total-hdd-space': '1073741824', 'free-hdd-space': '905969664',
        'architecture-name': 'arm64', 'board-name': 'RB5009UG+S+', 'cpu': 'ARM64', 'cpu-frequency': '1400',
    }],
    '/system/identity': [{'name': 'MADIX-Lab'}],
    '/system/routerboard': [{'model': 'RB5009UG+S+', 'serial-number': 'HG1234567', 'current-firmware': '7.15.3', 'routerboard': 'true'}],
    '/system/health': rows({'name': 'temperature', 'value': '41', 'type': 'C'}, {'name': 'voltage', 'value': '24.1', 'type': 'V'}),
    '/system/clock': [{'time': time.strftime('%H:%M:%S'), 'date': time.strftime('%Y-%m-%d')}],
    '/interface': rows(
        {'name': 'ether1', 'type': 'ether', 'mac-address': '48:A9:8A:10:00:01', 'running': 'true', 'disabled': 'false', 'rx-byte': '982374234123', 'tx-byte': '123987123', 'last-link-up-time': 'dec/01/2026 08:12:44', 'link-downs': '2', 'comment': 'WAN', 'dynamic': 'false'},
        {'name': 'ether2', 'type': 'ether', 'mac-address': '48:A9:8A:10:00:02', 'running': 'true', 'disabled': 'false', 'rx-byte': '34234123', 'tx-byte': '98723987123', 'last-link-up-time': 'dec/02/2026 10:01:02', 'link-downs': '0', 'comment': '', 'dynamic': 'false'},
        {'name': 'ether3', 'type': 'ether', 'mac-address': '48:A9:8A:10:00:03', 'running': 'false', 'disabled': 'false', 'rx-byte': '0', 'tx-byte': '0', 'last-link-up-time': '', 'link-downs': '14', 'comment': 'برج الشمال', 'dynamic': 'false'},
        {'name': 'ether4', 'type': 'ether', 'mac-address': '48:A9:8A:10:00:04', 'running': 'false', 'disabled': 'true', 'rx-byte': '0', 'tx-byte': '0', 'last-link-up-time': '', 'link-downs': '0', 'comment': '', 'dynamic': 'false'},
        {'name': 'bridge-lan', 'type': 'bridge', 'mac-address': '48:A9:8A:10:00:02', 'running': 'true', 'disabled': 'false', 'rx-byte': '7734234123', 'tx-byte': '8823987123', 'last-link-up-time': 'dec/01/2026 08:12:40', 'link-downs': '0', 'comment': '', 'dynamic': 'false'},
        {'name': 'ether5', 'type': 'ether', 'mac-address': '48:A9:8A:10:00:05', 'running': 'true', 'disabled': 'false', 'rx-byte': '2234123', 'tx-byte': '99123987', 'last-link-up-time': 'dec/04/2026 16:20:11', 'last-link-down-time': 'dec/04/2026 16:19:58', 'link-downs': '1', 'comment': 'كاميرا البوابة', 'dynamic': 'false'},
        {'name': 'sfp-sfpplus1', 'type': 'ether', 'mac-address': '48:A9:8A:10:00:09', 'running': 'true', 'disabled': 'false', 'rx-byte': '772234123', 'tx-byte': '1199123987', 'last-link-up-time': 'dec/01/2026 08:12:50', 'link-downs': '0', 'comment': 'ألياف البرج', 'dynamic': 'false'},
        {'name': '<pppoe-ahmad>', 'type': 'pppoe-in', 'mac-address': '', 'running': 'true', 'disabled': 'false', 'rx-byte': '1234123', 'tx-byte': '99887123', 'last-link-up-time': '', 'link-downs': '0', 'comment': '', 'dynamic': 'true'},
    ),
    '/interface/ethernet': rows(
        {'name': 'ether1', 'default-name': 'ether1', 'mac-address': '48:A9:8A:10:00:01', 'disabled': 'false', 'comment': 'WAN', 'rx-fcs-error': '0', 'rx-align-error': '0', 'rx-fragment': '0', 'rx-too-long': '3', 'tx-collision': '0', 'rx-bytes': '982374234123', 'tx-bytes': '123987123'},
        {'name': 'ether2', 'default-name': 'ether2', 'mac-address': '48:A9:8A:10:00:02', 'disabled': 'false', 'comment': '', 'rx-fcs-error': '340', 'rx-align-error': '12', 'rx-fragment': '4', 'rx-too-long': '0', 'tx-collision': '0', 'rx-bytes': '34234123', 'tx-bytes': '98723987123'},
        {'name': 'ether3', 'default-name': 'ether3', 'mac-address': '48:A9:8A:10:00:03', 'disabled': 'false', 'comment': 'برج الشمال', 'rx-fcs-error': '28', 'rx-align-error': '0', 'rx-fragment': '2', 'rx-too-long': '0', 'tx-collision': '0', 'rx-bytes': '0', 'tx-bytes': '0'},
        {'name': 'ether4', 'default-name': 'ether4', 'mac-address': '48:A9:8A:10:00:04', 'disabled': 'true', 'comment': '', 'rx-fcs-error': '0', 'rx-align-error': '0', 'rx-fragment': '0', 'rx-too-long': '0', 'tx-collision': '0', 'rx-bytes': '0', 'tx-bytes': '0'},
        {'name': 'ether5', 'default-name': 'ether5', 'mac-address': '48:A9:8A:10:00:05', 'disabled': 'false', 'comment': 'كاميرا البوابة', 'rx-fcs-error': '0', 'rx-align-error': '0', 'rx-fragment': '0', 'rx-too-long': '0', 'tx-collision': '0', 'rx-bytes': '2234123', 'tx-bytes': '99123987'},
        {'name': 'sfp-sfpplus1', 'default-name': 'sfp-sfpplus1', 'mac-address': '48:A9:8A:10:00:09', 'disabled': 'false', 'comment': 'ألياف البرج', 'rx-fcs-error': '0', 'rx-align-error': '0', 'rx-fragment': '0', 'rx-too-long': '0', 'tx-collision': '0', 'rx-bytes': '772234123', 'tx-bytes': '1199123987'},
    ),
    '/ip/hotspot': rows({'name': 'hs1', 'interface': 'bridge-lan', 'profile': 'hsprof1', 'address-pool': 'hs-pool', 'disabled': 'false'}),
    '/ip/hotspot/profile': rows({'name': 'default', 'html-directory': 'flash/hotspot', 'use-radius': 'false', 'radius-accounting': 'true'}, {'name': 'hsprof1', 'html-directory': 'flash/hotspot', 'dns-name': 'login.net', 'login-by': 'http-chap,cookie', 'use-radius': 'false', 'radius-accounting': 'true'}),
    '/ip/hotspot/user': rows(
        {'server': 'all', 'name': 'guest01', 'password': '1234', 'profile': 'default', 'limit-uptime': '1d', 'uptime': '2h3m', 'bytes-in': '123456789', 'bytes-out': '23456789', 'disabled': 'false', 'comment': 'ضيف المكتب', 'dynamic': 'false'},
        {'server': 'all', 'name': 'office', 'password': 'x', 'profile': '2M', 'limit-bytes-total': '10737418240', 'uptime': '12h', 'bytes-in': '5123456789', 'bytes-out': '223456789', 'disabled': 'true', 'comment': '', 'dynamic': 'false'},
        {'server': 'all', 'name': '583920', 'password': '583920', 'profile': 'sn-1', 'uptime': '1h', 'bytes-in': '22334455', 'bytes-out': '1122334', 'disabled': 'false', 'comment': 'sn:c12', 'dynamic': 'false'},
        {'server': 'all', 'name': 'default-trial', 'profile': 'default', 'disabled': 'false', 'comment': '', 'dynamic': 'true'},
    ),
    '/ip/hotspot/user/profile': rows({'name': 'default'}, {'name': '1M', 'rate-limit': '1M/1M'}, {'name': '2M', 'rate-limit': '2M/2M'}),
    '/ip/hotspot/active': rows(
        {'server': 'hs1', 'user': '583920', 'address': '10.5.50.12', 'mac-address': 'AA:BB:CC:00:11:22', 'login-by': 'http-chap', 'uptime': '1h2m3s', 'idle-time': '5s', 'session-time-left': '22h57m', 'bytes-in': '22334455', 'bytes-out': '334455667'},
        {'server': 'hs1', 'user': 'guest01', 'address': '10.5.50.17', 'mac-address': 'AA:BB:CC:00:11:33', 'login-by': 'cookie', 'uptime': '25m', 'idle-time': '1m', 'bytes-in': '1234567', 'bytes-out': '87654321'},
    ),
    '/ip/hotspot/host': rows(
        {'mac-address': 'AA:BB:CC:00:11:22', 'address': '10.5.50.12', 'to-address': '10.5.50.12', 'server': 'hs1', 'uptime': '1h2m', 'idle-time': '5s', 'bytes-in': '22334455', 'bytes-out': '334455667', 'authorized': 'true', 'bypassed': 'false'},
        {'mac-address': 'AA:BB:CC:00:11:33', 'address': '10.5.50.17', 'to-address': '10.5.50.17', 'server': 'hs1', 'uptime': '25m', 'idle-time': '1m', 'bytes-in': '1234567', 'bytes-out': '87654321', 'authorized': 'true', 'bypassed': 'false'},
        {'mac-address': 'AA:BB:CC:00:11:44', 'address': '10.5.50.21', 'to-address': '10.5.50.21', 'server': 'hs1', 'uptime': '3m', 'idle-time': '3m', 'bytes-in': '1234', 'bytes-out': '4321', 'authorized': 'false', 'bypassed': 'false'},
        {'mac-address': '11:22:33:44:55:66', 'address': '10.5.50.2', 'to-address': '10.5.50.2', 'server': 'hs1', 'uptime': '3d', 'idle-time': '0s', 'bytes-in': '99999999', 'bytes-out': '88888888', 'authorized': 'false', 'bypassed': 'true'},
    ),
    '/ip/hotspot/ip-binding': rows(
        {'mac-address': '11:22:33:44:55:66', 'type': 'bypassed', 'server': 'all', 'comment': 'كاميرا البرج', 'disabled': 'false'},
        {'mac-address': 'DE:AD:BE:EF:00:01', 'type': 'blocked', 'server': 'all', 'comment': '', 'disabled': 'false'},
    ),
    '/ip/hotspot/walled-garden': rows({'dst-host': '*.madix.net', 'action': 'allow', 'hits': '1532', 'comment': 'MADIX NEXUS'}, {'dst-host': 'pay.example.com', 'action': 'allow', 'hits': '12', 'comment': ''}),
    '/ip/hotspot/walled-garden/ip': rows({'dst-host': 'madix.org', 'dst-address': '', 'action': 'accept', 'comment': 'MADIX NEXUS'}),
    '/ip/hotspot/cookie': [],
    '/ppp/secret': rows(
        {'name': 'ahmad', 'password': 'p1', 'service': 'pppoe', 'profile': '10M', 'remote-address': '10.10.0.5', 'caller-id': '', 'disabled': 'false', 'comment': 'sn:s3', 'last-logged-out': 'dec/05/2026 22:10:01'},
        {'name': 'shop1', 'password': 'p2', 'service': 'pppoe', 'profile': 'default', 'disabled': 'false', 'comment': '', 'last-logged-out': 'dec/06/2026 01:02:03'},
        {'name': 'shop2', 'password': 'p3', 'service': 'any', 'profile': 'default', 'disabled': 'true', 'comment': ''},
    ),
    '/ppp/profile': rows({'name': 'default', 'only-one': 'default'}, {'name': '10M', 'rate-limit': '10M/10M', 'local-address': '10.10.0.1', 'remote-address': 'ppp-pool', 'dns-server': '8.8.8.8', 'only-one': 'yes'}),
    '/ppp/active': rows({'name': 'ahmad', 'service': 'pppoe', 'caller-id': 'AA:BB:CC:00:22:11', 'address': '10.10.0.5', 'uptime': '5h1m', 'encoding': ''}),
    '/ip/dhcp-server/lease': rows(
        {'address': '10.5.50.12', 'mac-address': 'AA:BB:CC:00:11:22', 'host-name': 'Galaxy-A54', 'server': 'dhcp1', 'status': 'bound', 'last-seen': '10s', 'expires-after': '50m', 'dynamic': 'true', 'disabled': 'false'},
        {'address': '10.5.50.17', 'mac-address': 'AA:BB:CC:00:11:33', 'host-name': 'iPhone', 'server': 'dhcp1', 'status': 'bound', 'last-seen': '1m', 'expires-after': '40m', 'dynamic': 'true', 'disabled': 'false'},
        {'address': '10.5.50.2', 'mac-address': '11:22:33:44:55:66', 'host-name': 'Camera', 'server': 'dhcp1', 'status': 'bound', 'last-seen': '1s', 'dynamic': 'false', 'disabled': 'false'},
        {'address': '10.5.50.40', 'mac-address': 'AA:BB:CC:00:99:99', 'host-name': '', 'server': 'dhcp1', 'status': 'waiting', 'last-seen': '2h', 'dynamic': 'true', 'disabled': 'false'},
    ),
    '/queue/simple': rows(
        {'name': 'shop1', 'target': '10.10.0.6/32', 'max-limit': '5M/10M', 'rate': '120000/2400000', 'bytes': '12345678/987654321', 'disabled': 'false', 'dynamic': 'false'},
        {'name': '<hotspot-583920>', 'target': '10.5.50.12/32', 'max-limit': '1M/2M', 'rate': '30000/1800000', 'bytes': '22334455/334455667', 'disabled': 'false', 'dynamic': 'true'},
    ),
    '/interface/wireless/registration-table': rows(
        {'interface': 'wlan1', 'mac-address': '74:4D:28:00:00:01', 'signal-strength': '-62dBm@6Mbps', 'signal-to-noise': '41', 'tx-ccq': '92', 'tx-rate': '130Mbps-20MHz/2S', 'rx-rate': '117Mbps-20MHz/2S', 'last-ip': '10.5.50.250', 'uptime': '6d2h11m'},
        {'interface': 'wlan1', 'mac-address': '74:4D:28:00:00:07', 'signal-strength': '-71dBm@6Mbps', 'signal-to-noise': '33', 'tx-ccq': '78', 'tx-rate': '65Mbps-20MHz/1S', 'rx-rate': '58.5Mbps-20MHz/1S', 'last-ip': '10.5.50.251', 'uptime': '1d4h'},
    ),
    '/ip/neighbor': rows(
        {'interface': 'ether2', 'address': '10.77.0.11', 'mac-address': '48:A9:8A:20:00:01', 'identity': 'MikroTik-2', 'platform': 'MikroTik', 'board': 'RB4011iGS+', 'version': '7.15.2', 'interface-name': 'ether5', 'discovered-by': 'mndp,lldp', 'uptime': '12d3h'},
        {'interface': 'ether2,bridge-lan', 'address': '10.5.50.250', 'mac-address': '74:4D:28:00:00:01', 'identity': 'AP-Roof', 'platform': 'MikroTik', 'board': 'SXTsq 5', 'version': '6.49.10', 'interface-name': 'wlan1', 'discovered-by': 'mndp', 'uptime': '40d'},
    ),
    '/log': [],
    '/ip/service': rows(
        {'name': 'api', 'port': '8728', 'address': '', 'disabled': 'false'},
        {'name': 'api-ssl', 'port': '8729', 'address': '', 'disabled': 'true'},
        {'name': 'winbox', 'port': '8291', 'address': '10.0.0.0/8', 'disabled': 'false'},
        {'name': 'ssh', 'port': '22', 'address': '', 'disabled': 'true'},
    ),
    '/file': rows(
        {'name': 'flash', 'type': 'disk'},
        {'name': 'flash/hotspot', 'type': 'directory', 'creation-time': '2026-11-01 10:00:00'},
        {'name': 'flash/hotspot/login.html', 'type': '.html file', 'size': '5120', 'creation-time': '2026-11-20 10:00:00'},
        {'name': 'flash/hotspot/status.html', 'type': '.html file', 'size': '2048', 'creation-time': '2026-11-20 10:00:00'},
        {'name': 'flash/hotspot/sn-config.js', 'type': '.js file', 'size': '320', 'creation-time': '2026-11-20 10:00:00'},
        {'name': 'sn-20261201-020000.backup', 'type': 'backup', 'size': '389120', 'creation-time': '2026-12-01 02:00:00'},
    ),
    '/user/active': rows({'address': '127.0.0.1', 'via': 'api'}),
    '/ip/route': rows({'dst-address': '0.0.0.0/0', 'gateway': '192.168.88.1', 'immediate-gw': '192.168.88.1%ether1', 'active': 'true', 'disabled': 'false'}),
    '/ip/address': rows({'address': '192.168.88.2/24', 'network': '192.168.88.0', 'interface': 'ether1'}, {'address': '10.5.50.1/24', 'network': '10.5.50.0', 'interface': 'bridge-lan'}),
    '/ip/arp': [],
    '/interface/bridge/host': rows(
        {'mac-address': '11:22:33:44:55:66', 'on-interface': 'ether5', 'interface': 'bridge-lan', 'local': 'false', 'external': 'false'},
        {'mac-address': '48:A9:8A:10:00:02', 'on-interface': 'bridge-lan', 'interface': 'bridge-lan', 'local': 'true', 'external': 'false'},
    ),
    '/system/scheduler': [],
    # RADIUS وUser Manager (RouterOS 7)
    '/radius': [],
    '/radius/incoming': [{'accept': 'false', 'port': '3799'}],
    '/ppp/aaa': [{'use-radius': 'false', 'accounting': 'true', 'interim-update': '0s'}],
    '/user-manager': [{'enabled': 'false', 'authentication-port': '1812', 'accounting-port': '1813'}],
    '/user-manager/user': [],
    '/user-manager/profile': [],
    '/user-manager/limitation': [],
    '/user-manager/profile-limitation': [],
    '/user-manager/user-profile': [],
    '/user-manager/router': [],
    '/user-manager/session': [],
    # DNS والجدار الناري (فلترة المحتوى): مدخلات صاحب الشبكة تبقى كما هي
    '/ip/dns': [{'servers': '8.8.8.8', 'allow-remote-requests': 'true', 'cache-size': '2048KiB'}],
    '/ip/dns/static': rows({'name': 'router.lan', 'address': '10.5.50.1', 'type': 'A', 'ttl': '1d'}),
    '/ip/firewall/nat': rows({'chain': 'srcnat', 'action': 'masquerade', 'out-interface': 'ether1', 'packets': '983421', 'bytes': '771234123', 'comment': ''}),
    '/ip/firewall/address-list': rows({'list': 'blocked', 'address': '203.0.113.7', 'comment': ''}),
}

topics = ['system,info', 'hotspot,info,debug', 'interface,info', 'system,error,critical', 'dhcp,warning', 'ppp,info']
msgs = ['user admin logged in via api', '583920 (10.5.50.12): logged in', 'ether3 link down', 'login failure for user root via ssh', 'dhcp1 offering lease without success', 'ahmad logged in, 10.10.0.5']
DB['/log'] = rows(*[{'time': '%02d:%02d:%02d' % (8 + i // 6, (i * 7) % 60, (i * 13) % 60), 'topics': topics[i % 6], 'message': msgs[i % 6]} for i in range(30)])


MONITOR = {
    'ether1': {'name': 'ether1', 'status': 'link-ok', 'auto-negotiation': 'done', 'rate': '1Gbps', 'full-duplex': 'true', 'advertising': '10M-baseT-half,10M-baseT-full,100M-baseT-half,100M-baseT-full,1G-baseT-half,1G-baseT-full', 'link-partner-advertising': '10M-baseT-half,10M-baseT-full,100M-baseT-half,100M-baseT-full,1G-baseT-half,1G-baseT-full'},
    'ether2': {'name': 'ether2', 'status': 'link-ok', 'auto-negotiation': 'done', 'rate': '100Mbps', 'full-duplex': 'true', 'advertising': '10M-baseT-half,10M-baseT-full,100M-baseT-half,100M-baseT-full,1G-baseT-half,1G-baseT-full', 'link-partner-advertising': '10M-baseT-half,10M-baseT-full,100M-baseT-half,100M-baseT-full,1G-baseT-half,1G-baseT-full'},
    'ether3': {'name': 'ether3', 'status': 'no-link', 'auto-negotiation': 'failed', 'advertising': '10M-baseT-half,10M-baseT-full,100M-baseT-half,100M-baseT-full,1G-baseT-half,1G-baseT-full'},
    'ether5': {'name': 'ether5', 'status': 'link-ok', 'auto-negotiation': 'done', 'rate': '100Mbps', 'full-duplex': 'true', 'advertising': '10M-baseT-half,10M-baseT-full,100M-baseT-half,100M-baseT-full,1G-baseT-half,1G-baseT-full', 'link-partner-advertising': '10M-baseT-half,10M-baseT-full,100M-baseT-half,100M-baseT-full',
               'poe-out': 'auto-on', 'poe-out-status': 'powered-on', 'poe-out-voltage': '24.1', 'poe-out-current': '187', 'poe-out-power': '4.5'},
    'sfp-sfpplus1': {'name': 'sfp-sfpplus1', 'status': 'link-ok', 'auto-negotiation': 'done', 'rate': '10Gbps', 'full-duplex': 'true', 'sfp-module-present': 'true', 'sfp-rx-loss': 'false',
                     'sfp-tx-fault': 'false', 'sfp-type': 'SFP/SFP+/SFP28', 'sfp-connector-type': 'LC', 'sfp-link-length-sm': '10km', 'sfp-vendor-name': 'MikroTik',
                     'sfp-vendor-part-number': 'S+31DLC10D', 'sfp-temperature': '38', 'sfp-supply-voltage': '3.291', 'sfp-tx-bias-current': '32', 'sfp-tx-power': '-2.104', 'sfp-rx-power': '-24.950'},
}
# الكابل مفصول: الزوج 3 مقطوع على 18 م من كابل طوله 52 م
SINGLETONS = ('/user-manager', '/radius/incoming', '/ppp/aaa', '/ip/dns')


def secs(v):
    total = 0
    for n, u in re.findall(r'(\d+)([wdhms])', v or ''):
        total += int(n) * {'w': 604800, 'd': 86400, 'h': 3600, 'm': 60, 's': 1}[u]
    return total


TDR = {'ether3': 'open:52,open:52,open:18,open:52'}
# الفحص العميق (المنفذ معطّل مؤقتاً): نهاية الكابل
DEEP = {'ether2': 'open:41,open:41,open:41,open:41', 'ether5': 'open:23,open:23,open:23,open:23'}


def enc_len(n):
    if n < 0x80:
        return bytes([n])
    if n < 0x4000:
        n |= 0x8000
        return n.to_bytes(2, 'big')
    if n < 0x200000:
        n |= 0xC00000
        return n.to_bytes(3, 'big')
    if n < 0x10000000:
        n |= 0xE0000000
        return n.to_bytes(4, 'big')
    return b'\xF0' + n.to_bytes(4, 'big')


class Handler(socketserver.BaseRequestHandler):
    def read_bytes(self, n):
        buf = b''
        while len(buf) < n:
            chunk = self.request.recv(n - len(buf))
            if not chunk:
                raise ConnectionError
            buf += chunk
        return buf

    def read_len(self):
        b = self.read_bytes(1)[0]
        if b & 0x80 == 0:
            return b
        if b & 0xC0 == 0x80:
            return ((b & 0x3F) << 8) + self.read_bytes(1)[0]
        if b & 0xE0 == 0xC0:
            r = self.read_bytes(2)
            return ((b & 0x1F) << 16) + (r[0] << 8) + r[1]
        if b & 0xF0 == 0xE0:
            r = self.read_bytes(3)
            return ((b & 0x0F) << 24) + (r[0] << 16) + (r[1] << 8) + r[2]
        r = self.read_bytes(4)
        return int.from_bytes(r, 'big')

    def read_sentence(self):
        words = []
        while True:
            n = self.read_len()
            if n == 0:
                return words
            words.append(self.read_bytes(n).decode('utf-8', 'replace'))

    def send(self, *sentences):
        data = b''
        for words in sentences:
            for w in words:
                b = w.encode('utf-8')
                data += enc_len(len(b)) + b
            data += b'\x00'
        self.request.sendall(data)

    def handle(self):
        try:
            while True:
                words = self.read_sentence()
                if not words:
                    continue
                self.dispatch(words)
        except (ConnectionError, OSError):
            return

    def dispatch(self, words):
        cmd = words[0]
        args, where, proplist = {}, {}, None
        tag = None
        for w in words[1:]:
            if w.startswith('='):
                k, _, v = w[1:].partition('=')
                if k == '.proplist':
                    proplist = v.split(',')
                else:
                    args[k] = v
            elif w.startswith('?'):
                k, _, v = w[1:].partition('=')
                where[k] = v
            elif w.startswith('.tag='):
                tag = w[5:]
        done = ['!done']
        out = []
        trap = None
        with LOCK:
            if cmd == '/login':
                pass
            elif cmd == '/ping' and 'interval' in args:
                # قياس جودة رابط: ثابت إلا ما يحدده الاختبار
                count = int(args.get('count', '5'))
                o = link_overrides().get('ping', {}).get(args.get('address', ''), {})
                lost = round(count * float(o.get('loss', 0)) / 100)
                for i in range(count):
                    row = {'seq': str(i), 'host': args.get('address', ''), 'sent': str(i + 1)}
                    if i < lost:
                        row['status'] = 'timeout'
                    else:
                        row.update({'size': '56', 'ttl': '64', 'time': '%gms' % (float(o.get('rtt', 3)) + i * 0.2)})
                    row['received'] = str(max(0, i + 1 - min(lost, i + 1)))
                    row['packet-loss'] = str(int(min(lost, i + 1) * 100 / (i + 1)))
                    out.append(row)
            elif cmd == '/ping':
                count = int(args.get('count', '4'))
                for i in range(count):
                    if i == 2:
                        out.append({'seq': str(i), 'host': args.get('address', ''), 'status': 'timeout', 'sent': str(i + 1), 'received': str(i), 'packet-loss': str(int((i + 1 - i) * 100 / (i + 1)))})
                    else:
                        out.append({'seq': str(i), 'host': args.get('address', ''), 'size': '56', 'ttl': '117', 'time': '%dms' % random.randint(18, 40), 'sent': str(i + 1), 'received': str(i + 1 - (1 if i > 2 else 0)), 'packet-loss': '0' if i < 2 else '25', 'avg-rtt': '24ms'})
            elif cmd == '/cancel':
                pass
            elif cmd == '/user-manager/user/monitor':
                key = args.get('numbers', '')
                user = next((r for r in DB['/user-manager/user'] if r['.id'] == key or r['name'] == key), None)
                if user is None:
                    trap = 'no such item'
                else:
                    ss = [x for x in DB['/user-manager/session'] if x.get('user') == user['name']]
                    out.append({
                        'total-sessions': str(len(ss)),
                        'total-uptime': '%ds' % sum(secs(x.get('uptime')) for x in ss),
                        'total-download': str(sum(int(x.get('download', 0)) for x in ss)),
                        'total-upload': str(sum(int(x.get('upload', 0)) for x in ss)),
                        'active-sessions': str(sum(1 for x in ss if x.get('active') == 'true')),
                    })
            elif cmd == '/interface/ethernet/monitor':
                port = args.get('numbers', '')
                row = next((r for r in DB['/interface/ethernet'] if r['name'] == port), None)
                if row is None:
                    trap = 'no such item'
                else:
                    out.append(MONITOR.get(port, {'name': port, 'status': 'no-link'}))
            elif cmd == '/interface/ethernet/cable-test':
                port = args.get('numbers', '')
                row = next((r for r in DB['/interface/ethernet'] if r['name'] == port), None)
                link = next((r for r in DB['/interface'] if r['name'] == port), {})
                if row is None:
                    trap = 'no such item'
                elif row.get('disabled') == 'true' and port in DEEP:
                    out.append({'name': port, 'status': 'no-link', 'cable-pairs': DEEP[port]})
                elif link.get('running') == 'true':
                    out.append({'name': port, 'status': 'link-ok'})
                else:
                    out.append({'name': port, 'status': 'no-link', 'cable-pairs': TDR.get(port, 'open:0,open:0,open:0,open:0')})
            elif cmd == '/interface/monitor-traffic':
                out.append({'name': args.get('interface', ''), 'rx-bits-per-second': str(random.randint(20_000_000, 60_000_000)), 'tx-bits-per-second': str(random.randint(2_000_000, 9_000_000))})
            elif cmd == '/system/backup/save':
                DB['/file'].extend(rows({'name': args.get('name', 'backup') + '.backup', 'type': 'backup', 'size': '391168', 'creation-time': time.strftime('%Y-%m-%d %H:%M:%S')}))
            elif cmd == '/export':
                DB['/file'].extend(rows({'name': args.get('file', 'export') + '.rsc', 'type': 'script', 'size': '18432', 'creation-time': time.strftime('%Y-%m-%d %H:%M:%S')}))
            elif cmd in ('/system/reboot', '/ip/hotspot/user/reset-counters', '/ip/dns/cache/flush'):
                pass
            elif cmd == '/tool/fetch':
                out.append({'status': 'finished', 'downloaded': '4'})
            elif cmd.endswith('/print') and cmd[:-6] in ('/interface/wifi/registration-table', '/interface/wifiwave2/registration-table'):
                trap = 'no such command prefix'
            elif cmd.endswith('/print'):
                menu = cmd[:-6]
                data = DB.get(menu, [])
                if menu == '/interface/wireless/registration-table':
                    sig = link_overrides().get('signal', {})
                    data = [dict(r, **({'signal-strength': '%sdBm@6Mbps' % sig[r['mac-address']]} if r['mac-address'] in sig else {})) for r in data]
                if menu == '/interface/ethernet' and 'stats' in args:
                    # أخطاء تزيد أثناء الفحص على ether2
                    for r in data:
                        if r['name'] == 'ether2':
                            r['rx-fcs-error'] = str(int(r['rx-fcs-error']) + random.randint(2, 6))
                if menu == '/ip/firewall/nat':
                    # قواعد الفلترة تلتقط طلبات DNS
                    for r in data:
                        if r.get('comment', '').startswith('madix-filter:') and r.get('disabled') != 'true':
                            r['packets'] = str(int(r.get('packets', '0')) + random.randint(3, 40))
                if menu == '/ip/firewall/address-list':
                    # PPP يضيف عنوان المشترك إلى قائمة ملفه عند اتصاله
                    lists = {p.get('name'): p.get('address-list', '') for p in DB['/ppp/profile']}
                    secrets = {x.get('name'): x.get('profile', 'default') for x in DB['/ppp/secret']}
                    dyn = [{'.id': '*D%d' % i, 'list': lists.get(secrets.get(a.get('name')), ''), 'address': a.get('address', ''), 'dynamic': 'true', 'disabled': 'false'}
                           for i, a in enumerate(DB['/ppp/active']) if lists.get(secrets.get(a.get('name')), '')]
                    data = data + dyn
                res = [r for r in data if all(r.get(k, '') == v for k, v in where.items())]
                if 'count-only' in args:
                    done = ['!done', '=ret=%d' % len(res)]
                else:
                    for r in res:
                        out.append({k: v for k, v in r.items() if proplist is None or k in proplist})
            elif cmd.endswith('/add') and cmd[:-4] in ('/user-manager/user', '/user-manager/profile', '/user-manager/limitation', '/user-manager/router') \
                    and any(r.get('name') == args.get('name') for r in DB.get(cmd[:-4], [])):
                trap = 'failure: entry with the same name already exists'
            elif cmd.endswith('/add'):
                menu = cmd[:-4]
                row = {'.id': nid()}
                row.update(args)
                if row.get('disabled') in ('yes', 'no'):
                    row['disabled'] = 'true' if row['disabled'] == 'yes' else 'false'
                row.setdefault('disabled', 'false')
                if menu == '/ip/firewall/nat':
                    row.setdefault('packets', '0')
                    row.setdefault('bytes', '0')
                DB.setdefault(menu, []).append(row)
                done = ['!done', '=ret=' + row['.id']]
            elif cmd.endswith('/set'):
                menu = cmd[:-4]
                given = '.id' in args
                ids = args.pop('.id', '').split(',')
                hit = False
                if args.get('disabled') in ('yes', 'no'):
                    args['disabled'] = 'true' if args['disabled'] == 'yes' else 'false'
                if menu in SINGLETONS and not given:
                    DB[menu][0].update(args)
                    hit = True
                for r in DB.get(menu, []):
                    if r.get('.id') in ids:
                        r.update(args)
                        hit = True
                if not hit and menu not in ('/system/identity', '/ip/service'):
                    trap = 'no such item'
            elif cmd.endswith('/remove'):
                menu = cmd[:-7]
                ids = args.get('.id', '').split(',')
                before = len(DB.get(menu, []))
                DB[menu] = [r for r in DB.get(menu, []) if r.get('.id') not in ids]
                if before == len(DB[menu]):
                    trap = 'no such item'
        t = ['.tag=' + tag] if tag else []
        if trap:
            self.send(['!trap', '=message=' + trap] + t, ['!done'] + t)
            return
        self.send(*([['!re'] + ['=%s=%s' % (k, v) for k, v in r.items()] + t for r in out] + [done + t]))


class Server(socketserver.ThreadingTCPServer):
    allow_reuse_address = True
    daemon_threads = True


if __name__ == '__main__':
    with Server(('127.0.0.1', 18728), Handler) as s:
        s.serve_forever()
