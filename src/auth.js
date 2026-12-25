import crypto from 'crypto';
import bcrypt from 'bcryptjs';
import { db } from './store.js';

const SESSION_COOKIE = 'educore_session';

export function findUserByEmail(email) {
  const normalized = String(email || '').trim().toLowerCase();
  return db.users.find((u) => u.email.toLowerCase() === normalized) || null;
}

export function verifyCredentials(email, password) {
  const user = findUserByEmail(email);
  if (!user || !user.is_active) return null;
  if (!bcrypt.compareSync(String(password || ''), user.passwordHash)) return null;
  return publicUser(user);
}

export function publicUser(user) {
  if (!user) return null;
  const { passwordHash, ...safe } = user;
  return safe;
}

export function createSession(res, user) {
  const token = crypto.randomBytes(24).toString('hex');
  db.sessions.set(token, {
    userId: user.id,
    createdAt: Date.now(),
  });
  res.cookie(SESSION_COOKIE, token, {
    httpOnly: true,
    sameSite: 'lax',
    path: '/',
    maxAge: 1000 * 60 * 60 * 12,
  });
  return token;
}

function readToken(req) {
  const cookieToken = req.cookies?.[SESSION_COOKIE];
  if (cookieToken) return cookieToken;
  const authHeader = String(req.headers?.authorization || '');
  if (authHeader.toLowerCase().startsWith('bearer ')) {
    return authHeader.slice(7).trim();
  }
  return null;
}

export function clearSession(req, res) {
  const token = readToken(req);
  if (token) {
    db.sessions.delete(token);
  }
  res.clearCookie(SESSION_COOKIE, { path: '/' });
}

export function attachUser(req, res, next) {
  const token = readToken(req);
  const session = token ? db.sessions.get(token) : null;
  const user = session ? db.users.find((u) => u.id === session.userId) : null;
  req.user = user ? publicUser(user) : null;
  res.locals.user = req.user;
  res.locals.tenant = db.getTenantForUser(req.user);
  res.locals.academicSessions = db.academicSessions;
  res.locals.academicTerms = db.academicTerms;
  res.locals.currentPath = req.path;
  next();
}

export function requireAuth(req, res, next) {
  if (!req.user) {
    return res.redirect('/login?next=' + encodeURIComponent(req.originalUrl));
  }
  next();
}

export function requireAuthApi(req, res, next) {
  if (!req.user) {
    return res.status(401).json({ error: 'Authentication required' });
  }
  next();
}
