const $ = (id) => document.getElementById(id);
const uidKey = 'santaUserId';
let userId = localStorage.getItem(uidKey);
let version = 0;
let lastMatchId = null;

if (!userId) {
  userId = 'web-' + crypto.randomUUID();
  localStorage.setItem(uidKey, userId);
}

function escapeHtml(value) {
  return String(value == null ? '' : value).replace(/[&<>"']/g, (c) => ({
    '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
  })[c]);
}

function fields() {
  return {
    id: userId,
    name: $('name').value,
    contact: $('contact').value,
    colors: $('colors').value.split(',').map((s) => s.trim()).filter(Boolean),
    hobby: $('hobby').value,
    activity: $('activity').value,
    character: $('character').value,
    about: $('about').value
  };
}

async function api(method, url, body) {
  const response = await fetch(url, {
    method,
    headers: { 'Content-Type': 'application/json' },
    body: body ? JSON.stringify(body) : undefined
  });
  const data = await response.json().catch(() => ({}));
  if (!response.ok || data.ok === false) throw new Error(data.error || 'Ошибка сервера');
  return data;
}

$('saveProfile').onclick = async () => {
  try {
    const data = await api('POST', '/api/users', fields());
    $('myId').textContent = 'Ваш ID: ' + data.user.id + ' (сохранён в браузере)';
    $('status').textContent = 'Профиль сохранён ✅';
    await loadState(true);
  } catch (error) { $('status').textContent = error.message; }
};

$('createOffer').onclick = async () => {
  try {
    await api('POST', '/api/offers', {
      authorId: userId,
      gifts: Number($('gifts').value),
      price: Number($('price').value),
      note: $('note').value
    });
    $('note').value = '';
    $('status').textContent = 'Предложение опубликовано 🎁';
    await loadState(true);
  } catch (error) { $('status').textContent = error.message; }
};

async function respond(offerId) {
  try {
    const data = await api('POST', '/api/offers/' + offerId + '/respond', { userId });
    if (data.matched) showMagic();
    await loadState(true);
  } catch (error) { $('status').textContent = error.message; }
}

async function cancel(offerId, targetId) {
  try {
    await api('DELETE', '/api/offers/' + offerId + '/response/' + targetId, { actorId: userId });
    await loadState(true);
  } catch (error) { $('status').textContent = error.message; }
}

function profileLine(user) {
  if (!user) return '';
  return [user.hobby, user.activity, user.character].filter(Boolean).join(' · ');
}

function renderOffers(offers) {
  const container = $('offers');
  if (!offers.length) {
    container.innerHTML = '<p class="hint">Пока нет предложений. Создайте первое!</p>';
    return;
  }
  container.innerHTML = offers.map((offer) => {
    const mine = offer.authorId === userId;
    const responded = offer.responses.some((r) => r.userId === userId);
    const author = offer.author || {};
    const filled = offer.responses.length;
    const slots = Array.from({ length: offer.gifts }, (_, i) =>
      '<span class="slot' + (i < filled ? ' filled' : '') + '">' + (i < filled ? '✓' : '') + '</span>'
    ).join('');
    const responses = offer.responses.map((r) => {
      const u = r.user || {};
      const canRemove = offer.status === 'open' && (mine || r.userId === userId);
      return '<div class="person">🎅 ' + escapeHtml(u.name || 'Участник') +
        (u.contact ? ' — ' + escapeHtml(u.contact) : '') +
        (canRemove ? ' <button class="ghost" onclick="cancel(\'' + offer.id + '\',\'' + r.userId + '\')">Отозвать</button>' : '') +
        '</div>';
    }).join('');
    const action = offer.status === 'magic'
      ? '<span class="magic-badge">✨ Магия!</span>'
      : mine
        ? '<span class="hint">Вы автор · откликов ' + filled + '/' + offer.gifts + '</span>'
        : responded
          ? '<span class="hint">Вы откликнулись ✅</span>'
          : '<button onclick="respond(\'' + offer.id + '\')">Откликнуться</button>';

    return '<article class="offer">' +
      '<div class="offer-head"><b>' + escapeHtml(author.name || 'Участник') + '</b>' +
      '<span class="price">' + offer.gifts + ' × ' + offer.price + ' ₽</span></div>' +
      '<p>' + escapeHtml(offer.note || 'Готов(а) сделать подарки') + '</p>' +
      '<div class="tags">' + (author.colors || []).map((c) => '<span class="tag">' + escapeHtml(c) + '</span>').join('') +
      (profileLine(author) ? '<span class="tag">' + escapeHtml(profileLine(author)) + '</span>' : '') + '</div>' +
      '<div class="slots">' + slots + '</div>' + responses + action + '</article>';
  }).join('');
}

function renderMatches(matches) {
  const card = $('magicCard');
  if (!matches.length) { card.classList.add('hidden'); return; }
  card.classList.remove('hidden');
  $('magic').innerHTML = matches.map((match) =>
    '<div class="offer"><b>🎁 Связка от ' + new Date(match.createdAt).toLocaleDateString('ru-RU') + '</b>' +
    match.participants.map((p) => '<div class="person">' + escapeHtml(p.name) +
      ' — ' + escapeHtml(p.contact || 'нет контакта') +
      '<div class="hint">' + escapeHtml(profileLine(p)) + '</div></div>').join('') + '</div>'
  ).join('');
}

function showMagic() {
  $('magicOverlay').classList.remove('hidden');
}

async function loadState(force) {
  try {
    const data = await api('GET', '/api/state?userId=' + encodeURIComponent(userId) + '&version=' + (force ? 0 : version));
    $('status').textContent = 'Онлайн ✅ · версия ' + data.version;
    if (data.unchanged) return;
    version = data.version;
    renderOffers(data.offers || []);
    renderMatches(data.matches || []);

    const current = (data.matches || [])[0];
    if (current && current.id !== lastMatchId) {
      const first = lastMatchId;
      lastMatchId = current.id;
      if (first !== null) showMagic();
    }
  } catch (error) {
    $('status').textContent = 'Нет связи: ' + error.message;
  }
}

async function bootstrap() {
  try {
    const data = await api('GET', '/api/state?userId=' + encodeURIComponent(userId) + '&version=0');
    const me = (data.users || []).find((user) => user.id === userId);
    if (me) {
      $('name').value = me.name || '';
      $('contact').value = me.contact || '';
      $('colors').value = (me.colors || []).join(', ');
      $('hobby').value = me.hobby || '';
      $('activity').value = me.activity || '';
      $('character').value = me.character || '';
      $('about').value = me.about || '';
      $('myId').textContent = 'Ваш ID: ' + userId;
    }
    version = data.version || 0;
    const current = (data.matches || [])[0];
    if (current) lastMatchId = current.id;
    renderOffers(data.offers || []);
    renderMatches(data.matches || []);
    $('status').textContent = 'Онлайн ✅ · версия ' + version;
  } catch (error) {
    $('status').textContent = 'Нет связи: ' + error.message;
  }
}

const socket = typeof io !== 'undefined' ? io() : null;
if (socket) {
  socket.on('state:changed', () => loadState(false));
  socket.on('magic', () => {
    showMagic();
    loadState(true);
  });
}
setInterval(() => loadState(false), 5000);

const canvas = $('snow');
const ctx = canvas.getContext('2d');
let flakes = [];
function resize() {
  canvas.width = window.innerWidth;
  canvas.height = window.innerHeight;
  flakes = Array.from({ length: 70 }, () => ({
    x: Math.random() * canvas.width,
    y: Math.random() * canvas.height,
    r: Math.random() * 2.5 + 1,
    s: Math.random() * 0.6 + 0.2
  }));
}
function drawSnow() {
  ctx.clearRect(0, 0, canvas.width, canvas.height);
  ctx.fillStyle = 'rgba(255,255,255,.85)';
  flakes.forEach((flake) => {
    flake.y += flake.s;
    flake.x += Math.sin(flake.y / 60) * 0.2;
    if (flake.y > canvas.height) { flake.y = -5; flake.x = Math.random() * canvas.width; }
    ctx.beginPath();
    ctx.arc(flake.x, flake.y, flake.r, 0, Math.PI * 2);
    ctx.fill();
  });
  requestAnimationFrame(drawSnow);
}
window.addEventListener('resize', resize);
resize();
drawSnow();
bootstrap();
