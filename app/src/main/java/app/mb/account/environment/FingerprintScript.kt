package app.mb.account.environment

/** One source for WebSettings, native client hints and the document-start script. */
internal class FingerprintScript(private val fingerprint: Fingerprint) {
    val device = fingerprint.device
    val platformVersion = "${device.androidVersion}.0.0"
    val browserBrand = "Chromium"
    val majorVersion = "130"
    val fullVersion = "$majorVersion.0.0.0"
    val userAgent = "Mozilla/5.0 (Linux; Android ${device.androidVersion}; ${device.model}) " +
        "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/$fullVersion Mobile Safari/537.36"

    // Split the seed into two exact JS integers. Never convert the Long to a JS Number.
    val script: String = """
        (() => {
          'use strict';
          const expose = (object, key, value) =>
            Object.defineProperty(object, key, {configurable: true, get: () => value});
          const language = '${fingerprint.language}', zone = '${fingerprint.timeZone}';
          const brands = Object.freeze([Object.freeze({brand:'$browserBrand', version:'$majorVersion'})]);
          const low = {brands, mobile:true, platform:'Android'};
          const high = {
            model:'${device.model}', platformVersion:'$platformVersion', architecture:'arm',
            bitness:'64', wow64:false, formFactors:['Mobile'], uaFullVersion:'$fullVersion',
            fullVersionList:[{brand:'$browserBrand', version:'$fullVersion'}]
          };
          expose(navigator, 'userAgent', '$userAgent');
          expose(navigator, 'appVersion', navigator.userAgent.slice(8));
          expose(navigator, 'platform', 'Linux armv8l');
          expose(navigator, 'userAgentData', Object.freeze({
            ...low, toJSON: () => ({...low}),
            async getHighEntropyValues(hints) {
              const result = {...low};
              for (const key of hints) {
                if (Object.prototype.hasOwnProperty.call(high, key)) {
                  result[key] = JSON.parse(JSON.stringify(high[key]));
                }
              }
              return result;
            }
          }));
          expose(navigator, 'language', language);
          expose(navigator, 'languages', Object.freeze([...new Set([language, language.split('-')[0]])]));
          expose(navigator, 'hardwareConcurrency', ${device.cores});
          expose(navigator, 'deviceMemory', ${device.memoryGiB});
          expose(navigator, 'maxTouchPoints', ${device.touchPoints});
          expose(window, 'devicePixelRatio', ${device.dpr});
          for (const key of ['width','availWidth']) expose(screen, key, ${device.cssWidth});
          for (const key of ['height','availHeight']) expose(screen, key, ${device.cssHeight});

          ${intlOverrides()}
          ${canvasOverrides()}
          for (const gl of [window.WebGLRenderingContext, window.WebGL2RenderingContext]) {
            if (!gl) continue;
            const get = gl.prototype.getParameter;
            gl.prototype.getParameter = function(p) {
              if (p === 37445 || p === 7936) return '${device.gpuVendor}';
              if (p === 37446 || p === 7937) return '${device.gpuRenderer}';
              return get.call(this, p);
            };
          }
        })();
    """.trimIndent()

    private fun intlOverrides() = """
        const NativeFormat = Intl.DateTimeFormat;
        const zoned = options => {
          if (options === null || (options && options.timeZone !== undefined)) return options;
          return Object.create(options === undefined ? null : Object(options), {timeZone:{value:zone}});
        };
        const defaults = ([locale = language, options]) => [locale, zoned(options)];
        Intl.DateTimeFormat = new Proxy(NativeFormat, {
          apply: (fn, self, args) => Reflect.apply(fn, self, defaults(args)),
          construct: (fn, args, ctor) => Reflect.construct(fn, defaults(args), ctor)
        });
        for (const key of ['toLocaleString','toLocaleDateString','toLocaleTimeString']) {
          const format = Date.prototype[key];
          Date.prototype[key] = function(locale = language, options) {
            return format.call(this, locale, zoned(options));
          };
        }
        // Compute the offset at the queried instant, including daylight saving changes.
        const clock = new NativeFormat('en-US', {
          timeZone:zone, hourCycle:'h23', year:'numeric', month:'numeric', day:'numeric',
          hour:'numeric', minute:'numeric', second:'numeric'
        });
        Date.prototype.getTimezoneOffset = function() {
          const t = this.getTime();
          if (!Number.isFinite(t)) return NaN;
          const parts = {};
          for (const p of clock.formatToParts(t)) parts[p.type] = Number(p.value);
          const local = Date.UTC(parts.year, parts.month-1, parts.day, parts.hour, parts.minute, parts.second);
          return (Math.floor(t / 1000) * 1000 - local) / 60000;
        };
    """.trimIndent()

    private fun canvasOverrides() = """
        const seedLow = ${fingerprint.seed.toInt()}, seedHigh = ${(fingerprint.seed ushr 32).toInt()};
        const proto = CanvasRenderingContext2D.prototype, read = proto.getImageData;
        function noise(image, left, top) {
          const data = image.data;
          if (!(data instanceof Uint8ClampedArray)) return image;
          for (let y = 0; y < image.height; ++y) {
            const row = Math.imul(top + y, 0x85ebca6b) ^ seedHigh;
            for (let x = 0; x < image.width; ++x) {
              const i = (y * image.width + x) * 4;
              if (!data[i+3]) continue;
              let h = Math.imul((left + x) ^ seedLow, 0x9e3779b1) ^ row;
              h = Math.imul(h ^ (h >>> 16), 0x7feb352d);
              h ^= h >>> 15;
              if ((h & 7) === 0 || (left + x === 0 && top + y === 0)) {
                data[i + ((h >>> 3) % 3)] ^= 1;
              }
            }
          }
          return image;
        }
        proto.getImageData = function(x, y, w, h) {
          const image = read.apply(this, arguments);
          return noise(image, (x|0) + Math.min(0,w|0), (y|0) + Math.min(0,h|0));
        };
        // Export from a temporary surface so repeated reads never accumulate noise.
        const canvasProto = HTMLCanvasElement.prototype;
        for (const key of ['toDataURL','toBlob']) {
          const encode = canvasProto[key];
          if (!encode) continue;
          canvasProto[key] = function(...args) {
            if (!this.width || !this.height) return encode.apply(this, args);
            const copy = document.createElement('canvas');
            copy.width = this.width;
            copy.height = this.height;
            const ctx = copy.getContext('2d');
            ctx.drawImage(this, 0, 0);
            ctx.putImageData(noise(read.call(ctx, 0, 0, copy.width, copy.height), 0, 0), 0, 0);
            return encode.apply(copy, args);
          };
        }
    """.trimIndent()
}
