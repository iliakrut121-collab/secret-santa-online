'use strict';

const express = require('express');
const cors = require('cors');
const fs = require('fs');
const http = require('http');
const path = require('path');
const crypto = require('crypto');
const { Server } = require('socket.io');

const app = express();
app.use(cors());
app.use(express.json({ limit: '256kb' }));

const PORT = Number(process.env.PORT) || 3000;
const DATA_FILE = path.join(__dirname, 'data.json');

function emptyState() {
  return { version: 1, users: {}, offers: {}, matches: {} };
}

function loadState() {
  try {
    const parsed = JSON.parse(fs.readFileSync(DATA_FILE, 'utf8'));
    return {
      version: Number(parsed.version) || 1,
      users: parsed.users && typeof parsed.users === 'object' ? parsed.users : {},
      offers: parsed.offers && typeof parsed.offers === 'object' ? parsed.offers : {},
      matches: parsed.matches && typeof parsed.matches === 'object' ? parsed.matches : {}
    };
  } catch (error) {
    return emptyState();
  }
}

let state = loadState();

function persist() {
  state.version += 1;
  const temporary = DATA_FILE + '.tmp';
  fs.writeFileSync(temporary, JSON.stringify(state, null, 2));
  fs.renameSync(temporary, DATA_FILE);
  return state.version;
}

function text(value, max) {
  return String(value == null ? '' : value).trim().slice(0, max);
}

function stringList(value, maxItems, maxLength) {
  if (Array.isArray(value)) {
    return value.slice(0, maxItems).map((item) => text(item, maxLength)).filter(Boolean);
  }
  if (typeof value === 'string' && value.trim()) {
    return value.split(',').slice(0, maxItems).map((item) => text(item, maxLength)).filter(Boolean);
  }
  return [];
}

function fail(res, code, message) {
  return res.status(code).json({ ok: false, error: message });
}

function userById(id) {
  return state.users[id] || null;
}

function sortedOffers() {
  return Object.values(state.offers).sort((a, b) => b.createdAt - a.createdAt);
}

function isMatched(viewerId, offer) {
  if (!viewerId || !offer) return false;
  if (offer.authorId === viewerId) return Boolean(offer.matchId);
  return Boolean(offer.matchId) && offer.responses.some((response) => response.userId === viewerId);
}

function publicUser(user, viewerId, offer, forceContact) {
  if (!user) return null;
  const copy = Object.assign({}, user);
  const canSeeContact = Boolean(
    forceContact ||
    (viewerId && (viewerId === user.id || isMatched(viewerId, offer)))
  );
  if (!canSeeContact) delete copy.contact;
  return copy;
}

function publicOffer(offer, viewerId) {
  return {
    id: offer.id,
    authorId: offer.authorId,
    author: publicUser(userById(offer.authorId), viewerId, offer),
    gifts: offer.gifts,
    price: offer.price,
    note: offer.note,
    status: offer.status,
    matchId: offer.matchId || null,
    createdAt: offer.createdAt,
    responses: offer.responses.map((response) => ({
      userId: response.userId,
      at: response.at,
      user: publicUser(userById(response.userId), viewerId, offer)
    }))
  };
}

function publicMatch(match, viewerId) {
  const offer = state.offers[match.offerId];
  return Object.assign({}, match, {
    participants: match.participantIds.map((id) => publicUser(userById(id), viewerId, offer, true))
  });
}

app.get('/api/health', (req, res) => {
  res.json({ ok: true, version: state.version, users: Object.keys(state.users).length, offers: Object.keys(state.offers).length });
});

app.post('/api/users', (req, res) => {
  const body = req.body || {};
  const id = text(body.id, 120);
  const name = text(body.name, 60);
  if (!id || !name) return fail(res, 400, 'Нужны id и имя');

  const user = {
    id,
    name,
    contact: text(body.contact, 160),
    colors: stringList(body.colors, 10, 40),
    hobby: text(body.hobby, 300),
    activity: text(body.activity, 300),
    character: text(body.character, 300),
    about: text(body.about, 800)
  };
  state.users[id] = user;
  persist();
  io.emit('state:changed', { version: state.version });
  res.json({ ok: true, user: publicUser(user, id, null) });
});

app.get('/api/users/:id', (req, res) => {
  const user = userById(req.params.id);
  if (!user) return fail(res, 404, 'Участник не найден');
  res.json({ ok: true, user: publicUser(user, req.params.id, null) });
});

app.post('/api/login', (req, res) => {
  const value = text((req.body || {}).value, 160).toLowerCase();
  if (!value) return fail(res, 400, 'Введите контакт или ID');

  const user = Object.values(state.users).find((item) =>
    item.id.toLowerCase() === value ||
    item.contact.toLowerCase() === value ||
    item.name.toLowerCase() === value
  );
  if (!user) return fail(res, 404, 'Участник не найден. Зарегистрируйтесь.');

  res.json({ ok: true, user: publicUser(user, user.id, null) });
});

app.post('/api/offers', (req, res) => {
  const body = req.body || {};
  const authorId = text(body.authorId, 120);
  if (!userById(authorId)) return fail(res, 400, 'Сначала зарегистрируйтесь');

  const gifts = Number(body.gifts);
  const price = Number(body.price);
  if (!Number.isInteger(gifts) || gifts < 1 || gifts > 20) return fail(res, 400, 'Число подарков должно быть от 1 до 20');
  if (!Number.isFinite(price) || price < 0 || price > 10000000) return fail(res, 400, 'Некорректная цена');

  const offer = {
    id: crypto.randomUUID(),
    authorId,
    gifts,
    price: Math.round(price),
    note: text(body.note, 500),
    status: 'open',
    matchId: null,
    responses: [],
    createdAt: Date.now()
  };
  state.offers[offer.id] = offer;
  persist();
  io.emit('state:changed', { version: state.version });
  io.emit('offer:created', { offerId: offer.id });
  res.json({ ok: true, offer: publicOffer(offer, authorId) });
});

app.post('/api/offers/:id/respond', (req, res) => {
  const offer = state.offers[req.params.id];
  if (!offer) return fail(res, 404, 'Объявление не найдено');

  const userId = text((req.body || {}).userId, 120);
  if (!userById(userId)) return fail(res, 400, 'Сначала зарегистрируйтесь');
  if (offer.authorId === userId) return fail(res, 400, 'Нельзя откликаться на своё объявление');
  if (offer.status !== 'open') return fail(res, 409, 'Выбор уже завершён');
  if (offer.responses.some((response) => response.userId === userId)) return fail(res, 409, 'Вы уже откликнулись');
  if (offer.responses.length >= offer.gifts) return fail(res, 409, 'Все подарки уже заняты');

  offer.responses.push({ userId, at: Date.now() });

  let match = null;
  if (offer.responses.length === offer.gifts) {
    match = {
      id: crypto.randomUUID(),
      offerId: offer.id,
      participantIds: [offer.authorId].concat(offer.responses.map((response) => response.userId)),
      createdAt: Date.now()
    };
    state.matches[match.id] = match;
    offer.status = 'magic';
    offer.matchId = match.id;
  }

  persist();
  io.emit('state:changed', { version: state.version });
  io.emit('offer:updated', { offerId: offer.id });
  if (match) io.emit('magic', { matchId: match.id, offerId: offer.id });
  res.json({ ok: true, matched: Boolean(match), matchId: match ? match.id : null, offer: publicOffer(offer, userId) });
});

app.delete('/api/offers/:id/response/:userId', (req, res) => {
  const offer = state.offers[req.params.id];
  if (!offer) return fail(res, 404, 'Объявление не найдено');
  if (offer.status !== 'open') return fail(res, 409, 'Выбор уже завершён, отклик нельзя изменить');

  const targetId = req.params.userId;
  const actorId = text((req.body || {}).actorId || req.query.actorId, 120);
  if (actorId !== targetId && actorId !== offer.authorId) return fail(res, 403, 'Недостаточно прав');

  const before = offer.responses.length;
  offer.responses = offer.responses.filter((response) => response.userId !== targetId);
  if (offer.responses.length === before) return fail(res, 404, 'Отклик не найден');

  persist();
  io.emit('state:changed', { version: state.version });
  io.emit('offer:updated', { offerId: offer.id });
  res.json({ ok: true, offer: publicOffer(offer, actorId) });
});

app.get('/api/state', (req, res) => {
  const viewerId = text(req.query.userId, 120);
  const version = Number(req.query.version) || 0;

  if (version === state.version) {
    return res.json({ ok: true, version: state.version, unchanged: true });
  }

  res.json({
    ok: true,
    version: state.version,
    unchanged: false,
    users: Object.values(state.users).map((user) => publicUser(user, viewerId, null)),
    offers: sortedOffers().map((offer) => publicOffer(offer, viewerId)),
    matches: Object.values(state.matches)
      .filter((match) => !viewerId || match.participantIds.includes(viewerId))
      .map((match) => publicMatch(match, viewerId))
  });
});

app.use(express.static(path.join(__dirname, 'public')));
app.get('*', (req, res) => {
  res.sendFile(path.join(__dirname, 'public', 'index.html'));
});

const server = http.createServer(app);
const io = new Server(server, { cors: { origin: '*' } });

io.on('connection', (socket) => {
  socket.emit('state:changed', { version: state.version });
});

server.listen(PORT, '0.0.0.0', () => {
  console.log('Secret Santa API is running on port ' + PORT);
});
