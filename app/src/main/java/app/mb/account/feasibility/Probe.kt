package app.mb.account.feasibility

import app.mb.account.environment.DevicePreset
import app.mb.account.environment.Fingerprint
import app.mb.account.environment.FingerprintScript

internal class Probe(slot: String) {
    // Keep the existing test profiles and cookies. Real environments own their seed, not a slot.
    private val fingerprint = when (slot) {
        "a" -> Fingerprint(DevicePreset.XIAOMI_13, 97L)
        "b" -> Fingerprint(DevicePreset.PIXEL_7_PRO, 98L, "America/Los_Angeles", "en-US")
        else -> error("Unknown test slot")
    }
    val profile = "mb_feas_$slot"
    val identity = FingerprintScript(fingerprint)
    val agent = identity.userAgent
    val script = identity.script

    val html = """
        <!doctype html><meta name="viewport" content="width=device-width,initial-scale=1">
        <meta http-equiv="Content-Security-Policy"
          content="default-src 'none'; script-src 'unsafe-inline'; connect-src https://$TARGET">
        <pre id="ip">出口 IP 检测中…</pre><div id="info"></div>
        <script>
        const line = s => {
          const d = document.createElement('p');
          d.textContent = s;
          document.getElementById('info').appendChild(d);
        };
        async function inspect() {
          const hints = await navigator.userAgentData.getHighEntropyValues(
            ['model','platformVersion','uaFullVersion']);
          const zone = Intl.DateTimeFormat().resolvedOptions().timeZone;
          if (navigator.userAgent !== '$agent' || hints.model !== '${identity.device.model}' ||
              hints.platform !== 'Android' || !hints.mobile ||
              hints.uaFullVersion !== '${identity.fullVersion}' ||
              hints.platformVersion !== '${identity.platformVersion}' ||
              navigator.language !== '${fingerprint.language}' || zone !== '${fingerprint.timeZone}' ||
              navigator.hardwareConcurrency !== ${identity.device.cores} ||
              navigator.deviceMemory !== ${identity.device.memoryGiB} ||
              navigator.maxTouchPoints !== ${identity.device.touchPoints} ||
              screen.width !== screen.availWidth || screen.height !== screen.availHeight ||
              screen.width !== ${identity.device.cssWidth} || screen.height !== ${identity.device.cssHeight} ||
              devicePixelRatio !== ${identity.device.dpr}) throw Error();
          line('UA ' + navigator.userAgent);
          line('UA-CH ' + hints.model + ' · Android ' + hints.platformVersion + ' · ' + hints.uaFullVersion);
          line(navigator.language + ' · ' + zone);
          line(screen.width + ' × ' + screen.height + ' · DPR ' + devicePixelRatio);
          line(navigator.hardwareConcurrency + ' 核 · ' + navigator.deviceMemory + ' GB · ' +
            navigator.maxTouchPoints + ' 点触控');
          const canvas = document.createElement('canvas');
          const ctx = canvas.getContext('2d');
          ctx.fillRect(0,0,8,8);
          const pixels = ctx.getImageData(0,0,8,8).data;
          // The first opaque black pixel must have exactly one toggled colour bit.
          if (pixels[0] + pixels[1] + pixels[2] !== 1) throw Error();
          let hash = 2166136261;
          for (const b of pixels) hash = Math.imul(hash ^ b,16777619);
          line('Canvas ' + (hash >>> 0).toString(16));
          const gl = document.createElement('canvas').getContext('webgl');
          if (gl && (gl.getParameter(gl.VENDOR) !== '${identity.device.gpuVendor}' ||
                     gl.getParameter(gl.RENDERER) !== '${identity.device.gpuRenderer}')) throw Error();
          line('WebGL ' + (gl ? gl.getParameter(gl.VENDOR)+' / '+gl.getParameter(gl.RENDERER) : '不可用'));
          line('上次 Cookie ' + (document.cookie || '空'));
          document.cookie = 'slot=$slot; Path=/; Secure; Max-Age=86400';
          line('当前 Cookie ' + (document.cookie || '写入失败'));
        }
        async function checkExit() {
          const controller = new AbortController();
          const timer = setTimeout(() => controller.abort(), 20000);
          try {
            const response = await fetch('https://$TARGET?format=json', {
              cache:'no-store', credentials:'omit', redirect:'error', signal:controller.signal
            });
            if (!response.ok) throw Error();
            const data = await response.json();
            if (!data.ip) throw Error();
            document.getElementById('ip').textContent = '出口 IP ' + data.ip;
            document.title = 'complete';
          } catch {
            document.title = 'failed';
          } finally {
            clearTimeout(timer);
          }
        }
        inspect().then(checkExit, () => { document.title = 'injection-failed'; });
        </script>
    """.trimIndent()
}
