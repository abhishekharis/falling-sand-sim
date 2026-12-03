const COLORS = {EMPTY:[0,0,0],STONE:[120,120,120],SAND:[222,196,120],WATER:[40,100,220],
  OIL:[110,70,30],FIRE:[255,120,20],SMOKE:[90,90,90]};
const canvas = document.getElementById('c');
const ctx = canvas.getContext('2d');
let W = 0, H = 0, selected = 'SAND', painting = false;

function paint(frame) {
  if (frame.width !== W || frame.height !== H) {
    W = frame.width; H = frame.height; canvas.width = W; canvas.height = H;
  }
  const img = ctx.createImageData(W, H);
  frame.cells.forEach((c, i) => {
    const [r, g, b] = COLORS[c] || COLORS.EMPTY;
    img.data[i*4] = r; img.data[i*4+1] = g; img.data[i*4+2] = b; img.data[i*4+3] = 255;
  });
  ctx.putImageData(img, 0, 0);
}

const proto = location.protocol === 'https:' ? 'wss' : 'ws';
function connect() {
  const ws = new WebSocket(`${proto}://${location.host}/ws/grid`);
  ws.onmessage = e => paint(JSON.parse(e.data));
  // The server closes viewers that fall too far behind; come back after a second.
  ws.onclose = () => setTimeout(connect, 1000);
}
connect();
fetch('/api/grid').then(r => r.json()).then(paint);

function place(e) {
  const rect = canvas.getBoundingClientRect();
  const x = Math.floor((e.clientX - rect.left) / rect.width * W);
  const y = Math.floor((e.clientY - rect.top) / rect.height * H);
  fetch('/api/particles', {method:'POST', headers:{'Content-Type':'application/json'},
    body: JSON.stringify({x, y, type: selected})});
}
canvas.addEventListener('mousedown', e => { painting = true; place(e); });
canvas.addEventListener('mousemove', e => { if (painting) place(e); });
window.addEventListener('mouseup', () => painting = false);

document.querySelectorAll('button[data-type]').forEach(b => b.onclick = () => {
  selected = b.dataset.type;
  document.querySelectorAll('button[data-type]').forEach(o => o.classList.toggle('sel', o === b));
});
document.getElementById('reset').onclick = () => fetch('/api/reset', {method:'POST'});
