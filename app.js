'use strict';

/* ───── 설정: 필요하면 여기만 고치면 됩니다 ───── */
const COUNTDOWN = 3;        // 촬영 전 카운트다운(초)
const REVIEW_MS = 1300;     // 찍은 사진을 잠깐 보여주는 시간
const IDLE_SEC = 120;       // 터치가 없을 때 첫 화면으로 돌아가는 시간(초)
const FILE_PREFIX = 'AION'; // 저장 파일 이름 앞부분

// 사진 칸 위치 (2400 x 3600 기준: x, y, 너비, 높이)
const OUT_W = 2400, OUT_H = 3600;
const SLOTS = [
  [122, 166, 1022, 1334], [1256, 166, 1024, 1334],
  [122, 1612, 1022, 1348], [1256, 1612, 1024, 1348],
];
const FRAMES = [
  { id: 'blue',  name: '하늘색 프레임' },
  { id: 'pink',  name: '분홍색 프레임' },
  { id: 'white', name: '흰색 프레임' },
];

const $ = id => document.getElementById(id);
const wait = ms => new Promise(r => setTimeout(r, ms));
const pct = v => (v * 100).toFixed(4) + '%';

let frame = FRAMES[0];
let shots = [];        // 찍은 사진(canvas)
let stream = null;
let busy = false;      // 카운트다운·검토 중
let session = 0;       // 닫거나 새로 시작하면 바뀌어 이전 동작을 취소
let file = null, photoUrl = null;
const overlays = {};

/* ───── 첫 화면 ───── */
FRAMES.forEach(f => {
  const b = document.createElement('button');
  b.type = 'button'; b.className = 'frame'; b.dataset.id = f.id;
  b.setAttribute('role', 'radio'); b.setAttribute('aria-label', f.name);
  b.innerHTML = `<img src="assets/thumb-${f.id}.webp" alt=""><span class="tick"><svg viewBox="0 0 24 24"><path d="M6 12.5l4 4 8-9"/></svg></span>`;
  b.onclick = () => selectFrame(f);
  $('frames').append(b);
  const img = new Image();
  img.src = `assets/frame-${f.id}.webp`;
  overlays[f.id] = img;
});
function selectFrame(f) {
  frame = f;
  document.querySelectorAll('.frame').forEach(b => b.setAttribute('aria-checked', b.dataset.id === f.id));
}
selectFrame(frame);

function show(id) {
  $('shoot').hidden = id !== 'shoot';
  $('result').hidden = id !== 'result';
}

$('start').onclick = () => { goFullscreen(); startShooting(); };
$('again').onclick = () => startShooting();
document.querySelectorAll('[data-close]').forEach(b => b.onclick = goHome);

function goHome() {
  session++; busy = false;
  stopCamera(); clearPhoto(); shots = [];
  selectFrame(FRAMES[0]);
  show('home');
}
function clearPhoto() {
  if (photoUrl) URL.revokeObjectURL(photoUrl);
  photoUrl = null; file = null;
  $('photo').removeAttribute('src');
}

/* ───── 카메라 ───── */
function notice(text, retry) {
  $('notice').classList.toggle('on', !!text);
  $('noticeText').textContent = text || '';
  $('retryCam').hidden = !retry;
}
function stopCamera() {
  if (stream) stream.getTracks().forEach(t => t.stop());
  stream = null; $('video').srcObject = null;
}
async function openCamera() {
  const my = session;
  if (stream && stream.getVideoTracks()[0].readyState === 'live') return true;
  stopCamera();
  if (!navigator.mediaDevices?.getUserMedia) {
    notice('이 주소에서는 카메라를 쓸 수 없어요.\nhttps:// 로 시작하는 주소로 열어주세요.');
    return false;
  }
  notice('카메라를 준비하고 있어요.\n권한 창이 뜨면 허용을 눌러주세요.');
  try {
    const s = await navigator.mediaDevices.getUserMedia({
      audio: false,
      video: { facingMode: 'user', width: { ideal: 1920 }, height: { ideal: 1440 } },
    });
    if (my !== session) { s.getTracks().forEach(t => t.stop()); return false; }
    stream = s;
    s.getVideoTracks()[0].addEventListener('ended', () => {
      if (stream === s) { stream = null; notice('카메라 연결이 끊겼어요.', true); update(); }
    });
    const v = $('video');
    v.srcObject = s;
    await v.play();
    while (!v.videoWidth) await wait(50);
    if (my !== session) return false;
    notice('');
    return true;
  } catch (e) {
    if (my !== session) return false;
    stopCamera();
    const m = {
      NotAllowedError: '카메라 권한이 꺼져 있어요.\n주소창 왼쪽 아이콘 → 권한에서\n카메라를 허용해 주세요.',
      NotFoundError: '카메라를 찾을 수 없어요.',
      NotReadableError: '다른 앱이 카메라를 쓰고 있어요.\n그 앱을 닫고 다시 시도해 주세요.',
    };
    notice(m[e.name] || '카메라를 열지 못했어요.', true);
    return false;
  }
}
$('retryCam').onclick = async () => { await openCamera(); update(); };

/* ───── 촬영 ───── */
async function startShooting() {
  session++; busy = false; shots = []; clearPhoto();
  buildStrip(); show('shoot'); hideStill(); $('count').textContent = '';
  update();
  await openCamera();
  update();
}

// 오른쪽 미리보기: 찍을 때마다 프레임이 채워짐
function buildStrip() {
  const box = $('strip');
  box.textContent = '';
  SLOTS.forEach(([x, y, w, h], i) => {
    const d = document.createElement('div');
    d.className = 'slot'; d.textContent = i + 1;
    Object.assign(d.style, { left: pct(x / OUT_W), top: pct(y / OUT_H), width: pct(w / OUT_W), height: pct(h / OUT_H) });
    box.append(d);
  });
  const img = new Image(); img.alt = ''; img.src = overlays[frame.id].src;
  box.append(img);
}

// 지금 찍는 칸에 겹칠 캐릭터를 카메라 화면 위에 그대로 보여줌
function setStage(i) {
  const [x, y, w, h] = SLOTS[i], o = $('stageFrame');
  $('stage').style.aspectRatio = `${w} / ${h}`;
  o.src = overlays[frame.id].src;
  Object.assign(o.style, { width: pct(OUT_W / w), left: pct(-x / w), top: pct(-y / h) });
}

function update() {
  const n = shots.length, done = n === 4, cur = Math.min(n, 3);
  if (!busy) setStage(cur);
  $('nth').textContent = cur + 1;
  $('bar').style.width = n * 25 + '%';
  $('hint').textContent = done ? '마음에 들면 완성하기를 눌러주세요'
    : `찰칵! 버튼을 누르면 ${COUNTDOWN}초 뒤 ${cur + 1}번째 사진을 찍어요`;
  $('snap').textContent = done ? '완성하기' : '찰칵 !';
  $('snap').disabled = busy || (!done && !stream);
  $('retake').disabled = busy || n === 0;
  document.querySelectorAll('#strip .slot').forEach((d, i) => {
    d.classList.toggle('now', i === n);
    d.querySelector('canvas')?.remove();
    if (shots[i]) {
      const c = document.createElement('canvas');
      c.width = 256; c.height = Math.round(256 * shots[i].height / shots[i].width);
      c.getContext('2d').drawImage(shots[i], 0, 0, c.width, c.height);
      c.style.cssText = 'inset:0;width:100%;height:100%';
      d.append(c);
    }
  });
}

function hideStill() { $('still').hidden = true; }
function showStill(c) {
  const s = $('still');
  s.width = c.width; s.height = c.height;
  s.getContext('2d').drawImage(c, 0, 0);
  s.hidden = false;
}

// 화면에 보이는 그대로(거울 방향) 칸 비율에 맞춰 잘라 저장
function capture(i) {
  const v = $('video'), [, , w, h] = SLOTS[i];
  const vw = v.videoWidth, vh = v.videoHeight, k = Math.min(vw / w, vh / h);
  const sw = w * k, sh = h * k;
  const c = document.createElement('canvas');
  c.width = w; c.height = h;
  const g = c.getContext('2d');
  g.imageSmoothingQuality = 'high';
  g.translate(w, 0); g.scale(-1, 1);
  g.drawImage(v, (vw - sw) / 2, (vh - sh) / 2, sw, sh, 0, 0, w, h);
  return c;
}
function replay(el, cls) { el.classList.remove(cls); void el.offsetWidth; el.classList.add(cls); }

$('snap').onclick = async () => {
  if (busy) return;
  if (shots.length === 4) return finish();
  const my = session, i = shots.length;
  busy = true; update();
  $('hint').textContent = '카메라를 보고 포즈를 취해주세요';
  for (let t = COUNTDOWN; t > 0; t--) {
    $('count').textContent = t; replay($('count'), 'pop');
    await wait(1000);
    if (my !== session) return;
  }
  $('count').textContent = '';
  if (!stream) { busy = false; update(); return; }
  const c = capture(i);
  replay($('flash'), 'go'); showStill(c);
  shots.push(c); update();
  $('hint').textContent = `${i + 1}번째 사진을 찍었어요`;
  await wait(REVIEW_MS);
  if (my !== session) return;
  busy = false;
  if (shots.length < 4) hideStill();
  update();
};

$('retake').onclick = () => {
  if (busy || !shots.length) return;
  shots.pop(); hideStill(); update();
  $('hint').textContent = `${shots.length + 1}번째 사진을 다시 찍어요`;
};

/* ───── 합성 · 저장 · 공유 ───── */
async function finish() {
  const my = session;
  busy = true; update(); $('hint').textContent = '사진을 만들고 있어요';
  try {
    const o = overlays[frame.id];
    await o.decode();
    const c = document.createElement('canvas');
    c.width = OUT_W; c.height = OUT_H;
    const g = c.getContext('2d');
    g.fillStyle = '#fff'; g.fillRect(0, 0, OUT_W, OUT_H);
    SLOTS.forEach(([x, y, w, h], i) => g.drawImage(shots[i], x - 3, y - 3, w + 6, h + 6));
    g.drawImage(o, 0, 0, OUT_W, OUT_H);
    const blob = await new Promise(r => c.toBlob(r, 'image/jpeg', 0.93));
    if (my !== session) return;
    if (!blob) throw new Error('toBlob');
    const d = new Date(), p = v => String(v).padStart(2, '0');
    const name = `${FILE_PREFIX}_${d.getFullYear()}${p(d.getMonth() + 1)}${p(d.getDate())}_${p(d.getHours())}${p(d.getMinutes())}${p(d.getSeconds())}.jpg`;
    file = new File([blob], name, { type: 'image/jpeg' });
    photoUrl = URL.createObjectURL(file);
    $('photo').src = photoUrl;
    $('saved').textContent = ''; $('save').textContent = '앨범에 다운로드';
    busy = false; stopCamera(); show('result');
  } catch (e) {
    if (my !== session) return;
    busy = false; update(); $('hint').textContent = '사진을 만들지 못했어요. 다시 눌러주세요';
  }
}

$('save').onclick = () => {
  if (!file) return;
  const a = document.createElement('a');
  a.href = photoUrl; a.download = file.name;
  document.body.append(a); a.click(); a.remove();
  $('save').textContent = '한 번 더 다운로드';
  $('saved').textContent = '저장했어요!\n갤러리 앱 → Download 앨범에서 볼 수 있어요';
};

let sharing = false;
$('share').onclick = async () => {
  if (!file || sharing) return;
  if (!navigator.canShare?.({ files: [file] })) {
    $('saved').textContent = '이 브라우저는 바로 공유를 지원하지 않아요. 저장한 뒤 갤러리에서 공유해 주세요';
    return;
  }
  sharing = true;
  try { await navigator.share({ files: [file] }); }
  catch (e) { if (e.name !== 'AbortError') $('saved').textContent = '공유하지 못했어요. 다시 눌러주세요'; }
  sharing = false; touched = Date.now();
};

/* ───── 부스 운영용 ───── */
let touched = Date.now();
addEventListener('pointerdown', () => { touched = Date.now(); }, true);
setInterval(() => {
  const open = !$('shoot').hidden || !$('result').hidden;
  if (!open || sharing || busy || document.hidden) { touched = Date.now(); $('idle').textContent = ''; return; }
  const left = IDLE_SEC - Math.floor((Date.now() - touched) / 1000);
  $('idle').textContent = left <= 15 ? `${Math.max(left, 0)}초 뒤 처음 화면으로 돌아가요` : '';
  if (left <= 0) goHome();
}, 500);

async function goFullscreen() {
  try {
    if (!document.fullscreenElement && !matchMedia('(display-mode: fullscreen)').matches)
      await document.documentElement.requestFullscreen({ navigationUI: 'hide' });
    await screen.orientation.lock('landscape');
  } catch (e) {}
}
async function keepAwake() { try { await navigator.wakeLock.request('screen'); } catch (e) {} }
keepAwake();
document.addEventListener('visibilitychange', () => {
  if (document.hidden) return;
  keepAwake();
  if (!$('shoot').hidden && !busy) openCamera().then(update);
});
addEventListener('contextmenu', e => e.preventDefault());
if ('serviceWorker' in navigator && location.protocol === 'https:') navigator.serviceWorker.register('sw.js').catch(() => {});
