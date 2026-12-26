package app.mb.account.feasibility

internal class Probe(val slot: String) {
    private val seed = slot.single().code
    val profile = "mb_feas_$slot"
    val agent = "Mozilla/5.0 (Linux; Android 14; Probe-$seed) AppleWebKit/537.36 " +
        "(KHTML, like Gecko) Chrome/130.0.0.0 Mobile Safari/537.36"
    val script = """
        (() => {
          if (window.probeSeed) return;
          const ctx = CanvasRenderingContext2D.prototype, read = ctx.getImageData;
          ctx.getImageData = function(...args) {
            const image = read.apply(this,args);
            image.data[0] ^= $seed;
            return image;
          };
          for (const type of [window.WebGLRenderingContext,window.WebGL2RenderingContext]) {
            if (!type) continue;
            const get = type.prototype.getParameter;
            type.prototype.getParameter = function(p) {
              if (p === 37445 || p === 7936) return 'Probe Vendor $seed';
              if (p === 37446 || p === 7937) return 'Probe GPU $seed';
              return get.call(this,p);
            };
          }
          window.probeSeed = $seed;
        })()
    """.trimIndent()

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
        const controller = new AbortController();
        const timer = setTimeout(() => controller.abort(), 20000);
        fetch('https://$TARGET?format=json', {
          cache:'no-store', credentials:'omit', redirect:'error', signal:controller.signal
        }).then(r => {
          if (!r.ok) throw Error();
          return r.json();
        }).then(data => {
          if (!data.ip) throw Error();
          document.getElementById('ip').textContent = '出口 IP ' + data.ip;
          document.title = "complete";
        }).catch(() => {
          document.getElementById('ip').textContent = '检测失败，请检查代理';
          document.title = 'failed';
        }).finally(() => clearTimeout(timer));
        function inspect(retries) {
          if (!window.probeSeed && retries) return setTimeout(() => inspect(retries-1),50);
          if (!window.probeSeed) line('注入失败');
          line('UA ' + navigator.userAgent);
          const canvas = document.createElement('canvas');
          const ctx = canvas.getContext('2d');
          ctx.fillRect(0,0,8,8);
          let hash = 2166136261;
          for (const b of ctx.getImageData(0,0,8,8).data) hash = Math.imul(hash ^ b,16777619);
          line('Canvas ' + (hash >>> 0).toString(16));
          const gl = document.createElement('canvas').getContext('webgl');
          line('WebGL ' + (gl ? gl.getParameter(gl.VENDOR)+' / '+gl.getParameter(gl.RENDERER) : '不可用'));
          line('上次 Cookie ' + (document.cookie || '空'));
          document.cookie = 'slot=$slot; Path=/; Secure; Max-Age=86400';
          line('当前 Cookie ' + (document.cookie || '写入失败'));
        }
        inspect(40);
        </script>
    """.trimIndent()
}
