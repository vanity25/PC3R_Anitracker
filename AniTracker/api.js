// ============================================================
// api.js — Couche d'accès à l'API REST d'AniTracker.
//
// Ce module est la SEULE porte d'entrée vers le serveur. Tout
// le reste du client (app.js + écrans) ne fait qu'appeler les
// fonctions exportées ici, sans connaître l'URL ni la méthode HTTP.
//
// Toutes les requêtes :
//   - utilisent Content-Type: application/json en UTF-8 ;
//   - envoient le cookie JSESSIONID via credentials:'include' ;
//   - lèvent une ApiError typée si la réponse n'est pas 2xx.
// ============================================================

const BASE = "/AniTracker/api";

/**
 * Erreur typée renvoyée par toutes les fonctions de l'API.
 * Contient le code HTTP et le message renvoyé par le serveur
 * (champ `message` de l'objet ApiError côté Java).
 */
export class ApiError extends Error {
  constructor(status, message) {
    super(message);
    this.name = "ApiError";
    this.status = status;
  }
}

/**
 * Requête HTTP de bas niveau. Ne devrait pas être appelée
 * directement par les écrans — utiliser les méthodes ci-dessous.
 */
async function request(method, path, body) {
  let res;
  try {
    res = await fetch(`${BASE}${path}`, {
      method,
      headers: body ? { "Content-Type": "application/json" } : undefined,
      credentials: "include",
      body: body ? JSON.stringify(body) : undefined,
    });
  } catch (e) {
    // Erreur réseau
    throw new ApiError(0, "Le serveur est injoignable");
  }

  // 204 No Content (logout, delete...) : pas de corps à parser.
  if (res.status === 204) return null;

  // Si la réponse n'a pas de corps, fetch().json() jette. On lit
  // d'abord en texte puis on tente le parse.
  const raw = await res.text();
  const data = raw ? JSON.parse(raw) : null;

  if (!res.ok) {
    const msg = (data && data.message) || `HTTP ${res.status}`;
    throw new ApiError(res.status, msg);
  }
  return data;
}

// Helper pour les query strings (saute les undefined et null).
function qs(params) {
  const entries = Object.entries(params || {}).filter(
    ([, v]) => v !== undefined && v !== null && v !== "",
  );
  if (entries.length === 0) return "";
  const usp = new URLSearchParams();
  for (const [k, v] of entries) usp.set(k, v);
  return "?" + usp.toString();
}

// ============================================================
// Auth / sessions
// ============================================================

export const auth = {
  /** POST /api/sessions — connexion. Renvoie le User. */
  login: (email, password) =>
    request("POST", "/sessions", { email, password }),

  /** POST /api/users — inscription. Renvoie le User créé. */
  register: (username, email, password) =>
    request("POST", "/users", { username, email, password }),

  /** DELETE /api/sessions/current — déconnexion. */
  logout: () => request("DELETE", "/sessions/current"),

  /**
   * GET /api/sessions/current — qui suis-je ?
   * Renvoie le User connecté ou null si 401 (non connecté).
   */
  async current() {
    try {
      return await request("GET", "/sessions/current");
    } catch (e) {
      if (e instanceof ApiError && e.status === 401) return null;
      throw e;
    }
  },
};

// ============================================================
// Utilisateur courant
// ============================================================

export const users = {
  /** GET /api/users/me */
  me: () => request("GET", "/users/me"),

  /** PUT /api/users/me */
  updateMe: (username, email) =>
    request("PUT", "/users/me", { username, email }),
};

// ============================================================
// Catalogue d'animés
// ============================================================

export const anime = {
  /** GET /api/anime/seasonal */
  seasonal: () => request("GET", "/anime/seasonal"),

  /** GET /api/anime/top?page=N */
  top: (page = 1) => request("GET", `/anime/top${qs({ page })}`),

  /** GET /api/anime/search?q=...&page=N */
  search: (q, page = 1) => request("GET", `/anime/search${qs({ q, page })}`),

  /** GET /api/anime/discovery */
  discovery: () => request("GET", "/anime/discovery"),

  /** GET /api/anime/{malId} */
  byId: (malId) => request("GET", `/anime/${malId}`),
};

// ============================================================
// Watchlist personnelle
// ============================================================

export const watchlist = {
  /** GET /api/watchlist?status=...&page=N&size=N */
  list: (status, page = 1, size = 25) =>
    request("GET", `/watchlist${qs({ status, page, size })}`),

  /** PUT /api/watchlist/{malId} — ajoute ou change le statut. */
  upsert: (malId, status) =>
    request("PUT", `/watchlist/${malId}`, { status }),

  /** DELETE /api/watchlist/{malId} */
  remove: (malId) => request("DELETE", `/watchlist/${malId}`),
};

// Constantes des statuts (alignées sur WatchlistEntry côté Java).
export const STATUS = {
  PLAN_TO_WATCH: "PLAN_TO_WATCH",
  WATCHING: "WATCHING",
  COMPLETED: "COMPLETED",
  DROPPED: "DROPPED",
};

export const STATUS_LABEL = {
  PLAN_TO_WATCH: "À voir",
  WATCHING: "En cours",
  COMPLETED: "Terminé",
  DROPPED: "Abandonné",
};

// ============================================================
// Avis et likes
// ============================================================

export const reviews = {
  /** GET /api/reviews/anime/{malId}?page=N */
  forAnime: (malId, page = 1) =>
    request("GET", `/reviews/anime/${malId}${qs({ page })}`),

  /** POST /api/reviews/anime/{malId} — body {rating, comment}. */
  create: (malId, rating, comment) =>
    request("POST", `/reviews/anime/${malId}`, { rating, comment }),

  /** PUT /api/reviews/{reviewId} */
  update: (reviewId, rating, comment) =>
    request("PUT", `/reviews/${reviewId}`, { rating, comment }),

  /** DELETE /api/reviews/{reviewId} */
  remove: (reviewId) => request("DELETE", `/reviews/${reviewId}`),

  /** POST /api/reviews/{reviewId}/likes */
  like: (reviewId) => request("POST", `/reviews/${reviewId}/likes`),

  /** DELETE /api/reviews/{reviewId}/likes */
  unlike: (reviewId) => request("DELETE", `/reviews/${reviewId}/likes`),
};

// ============================================================
// Statistiques
// ============================================================

export const stats = {
  /** GET /api/stats/me */
  me: () => request("GET", "/stats/me"),

  /** GET /api/stats/user/{username} */
  byUsername: (username) =>
    request("GET", `/stats/user/${encodeURIComponent(username)}`),
};
