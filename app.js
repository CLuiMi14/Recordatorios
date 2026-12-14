(() => {
const $ = id => document.getElementById(id);
const K = 'alarma-prueba:v1';
let state = JSON.parse(localStorage.getItem(K) || 'null');
let alarmAudio = null, keepAudio = null, timer = null;
const save = () => localStorage.setItem(K, JSON.stringify(state));
const hora = ms => new Date(ms).toLocaleTimeString('es-CL');
const dur = ms => { const a = Math.abs(ms); return Math.floor(a/60000) + ' min ' + Math.round(a%60000/1000) + ' s'; };

function wav(seconds, fn) {
  const sr = 8000, n = Math.floor(sr*seconds), buf = new ArrayBuffer(44+n*2), v = new DataView(buf);
  const w = (o,s) => { for (let i=0;i<s.length;i++) v.setUint8(o+i, s.charCodeAt(i)); };
  w(0,'RIFF'); v.setUint32(4,36+n*2,true); w(8,'WAVEfmt '); v.setUint32(16,16,true);
  v.setUint16(20,1,true); v.setUint16(22,1,true); v.setUint32(24,sr,true); v.setUint32(28,sr*2,true);
  v.setUint16(32,2,true); v.setUint16(34,16,true); w(36,'data'); v.setUint32(40,n*2,true);
  for (let i=0;i<n;i++) v.setInt16(44+i*2, Math.round(fn(i/sr)*32767), true);
  return URL.createObjectURL(new Blob([buf], {type:'audio/wav'}));
}
const beepUrl = () => wav(1, t => (t%0.5) < 0.3 ? 0.8*Math.sin(2*Math.PI*880*t) : 0);
const silenceUrl = () => wav(5, () => 0);

function render() {
  const inf = $('informe');
  if (!state) { $('estado').textContent = 'Sin alarma'; inf.textContent = ''; return; }
  if (!state.fired) {
    const left = state.target - Date.now();
    $('estado').textContent = 'Falta ' + dur(left);
    inf.textContent = 'Modo ' + (state.keep ? 'B (audio silencioso)' : 'A (normal)') + '\nDebe sonar a las ' + hora(state.target);
  } else {
    const late = state.detected - state.target;
    $('estado').textContent = '🔔 Detectada';
    inf.textContent = 'Modo ' + (state.keep ? 'B (audio silencioso)' : 'A (normal)') +
      '\nDebía sonar: ' + hora(state.target) +
      '\nLa página lo detectó: ' + hora(state.detected) +
      '\nDiferencia: ' + (late < 5000 ? 'menos de 5 s ✅' : dur(late) + ' tarde ⚠️') +
      '\n(Si la diferencia es grande, el teléfono durmió la página.)';
  }
}

function ring() {
  try {
    alarmAudio = new Audio(beepUrl()); alarmAudio.loop = true;
    alarmAudio.play().catch(() => { $('informe').textContent += '\nEl navegador bloqueó el sonido.'; });
  } catch (e) {}
  if (navigator.vibrate) navigator.vibrate([500,200,500,200,500]);
  if ('serviceWorker' in navigator && Notification.permission === 'granted') {
    navigator.serviceWorker.ready.then(r => r.showNotification('⏰ Alarma de prueba', {
      body: 'Toca para abrir y ver la hora de detección', vibrate: [500,200,500,200,500],
      requireInteraction: true, tag: 'alarma-prueba'
    }));
  }
}

function tick() {
  if (!state || state.fired) return render();
  if (Date.now() >= state.target) {
    state.fired = true; state.detected = Date.now(); save(); ring();
    if (keepAudio) { keepAudio.pause(); keepAudio = null; }
    clearInterval(timer);
  }
  render();
}

async function start() {
  const min = Math.max(0.5, parseFloat($('min').value) || 10);
  try { if ('Notification' in window) await Notification.requestPermission(); } catch (e) {}
  try { if ('serviceWorker' in navigator) await navigator.serviceWorker.register('sw.js'); } catch (e) {}
  const keep = $('keep').checked;
  state = { target: Date.now() + min*60000, minutes: min, keep, created: Date.now(), fired: false };
  save();
  if (keep) { keepAudio = new Audio(silenceUrl()); keepAudio.loop = true; keepAudio.play().catch(() => {}); }
  clearInterval(timer); timer = setInterval(tick, 1000); tick();
}

$('go').onclick = start;
$('off').onclick = () => { if (alarmAudio) alarmAudio.pause(); if (navigator.vibrate) navigator.vibrate(0); };
$('reset').onclick = () => {
  if (alarmAudio) alarmAudio.pause();
  if (keepAudio) keepAudio.pause();
  clearInterval(timer); state = null; localStorage.removeItem(K); render();
};
document.addEventListener('visibilitychange', tick);
if (state && !state.fired) { timer = setInterval(tick, 1000); }
tick();
})();
