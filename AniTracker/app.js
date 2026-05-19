// ============================================================
// app.js — Routage, rendu et gestion des évènements.
//
// L'application est mono-page : un seul `index.html`, un seul
// conteneur <main id="app">, et 6 écrans définis sous forme de
// <template>. Ce fichier choisit quel écran afficher selon le
// fragment d'URL (#/home, #/anime/16498, ...) et orchestre les
// appels à `api.js`.
// ============================================================

import {
    auth, users, anime, watchlist, reviews, stats,
    STATUS, STATUS_LABEL, ApiError,
} from "./api.js";

// ============================================================
// État global (module-scope, pas de state-manager)
// ============================================================

let currentUser = null;

// ============================================================
// Helpers DOM
// ============================================================

const $ = (sel, root = document) => root.querySelector(sel);
const $$ = (sel, root = document) => root.querySelectorAll(sel);

/** Clone le contenu d'un <template> dans un DocumentFragment. */
function clone(templateId) {
    const tpl = document.getElementById(templateId);
    if (!tpl) throw new Error("Template inconnu : " + templateId);
    return tpl.content.cloneNode(true);
}

/**
 * Remplit tous les [data-bind] d'un noeud avec les valeurs de `data`.
 * Pour les <img>, met à jour `src` ; sinon `textContent`.
 */
function bind(root, data) {
    for (const el of root.querySelectorAll("[data-bind]")) {
        const key = el.dataset.bind;
        if (!(key in data)) continue;
        const val = data[key];
        if (el.tagName === "IMG") {
            el.src = val ?? "";
        } else {
            el.textContent = val ?? "";
        }
    }
}

/**
 * Remplace le contenu de <main id="app"> par un écran fraîchement
 * cloné, et retourne ce conteneur (pour pouvoir le requêter ensuite).
 */
function render(screenId) {
    const main = $("#app");
    main.replaceChildren(clone(screenId));
    applyAuthVisibility();   // ré-applique aux nouveaux noeuds
    return main;
}

// ============================================================
// Toasts et bannière d'erreur
// ============================================================

function showToast(message, ms = 3500) {
    const el = document.createElement("div");
    el.className = "toast";
    el.textContent = message;
    $("#toast-area").appendChild(el);
    setTimeout(() => el.remove(), ms);
}

function showBanner(message) {
    const b = $("#error-banner");
    b.textContent = message;
    b.hidden = false;
}

function hideBanner() {
    $("#error-banner").hidden = true;
}

function handleError(err) {
    if (err instanceof ApiError) {
        // 401 sur route privée = session expirée -> retour à l'auth.
        if (err.status === 401 && currentUser) {
            currentUser = null;
            location.hash = "#/auth";
            showToast("Session expirée, reconnectez-vous.");
            return;
        }
        if (err.status === 0 || err.status >= 500) {
            showBanner(err.message);
        } else {
            showToast(err.message);
        }
    } else {
        console.error(err);
        showToast("Une erreur est survenue.");
    }
}

// ============================================================
// Topbar et état d'authentification
// ============================================================

/**
 * Applique la visibilité des éléments marqués `data-auth-only` et
 * `data-anon-only` selon `currentUser`. Doit être ré-appelée après
 * chaque `render()` car les nouveaux clones de <template> repartent
 * tous avec leurs attributs `hidden` d'origine.
 */
function applyAuthVisibility() {
    for (const el of $$("[data-auth-only]")) {
        el.hidden = !currentUser;
    }
    for (const el of $$("[data-anon-only]")) {
        el.hidden = !!currentUser;
    }
}

function setAuthState(user) {
    currentUser = user;
    applyAuthVisibility();
}

// Évènements globaux de la topbar — délégation depuis <body>.
document.addEventListener("click", async (e) => {
    const action = e.target.closest("[data-action]")?.dataset.action;
    if (!action) return;

    if (action === "logout") {
        e.preventDefault();
        try {
            await auth.logout();
        } catch {/* silencieux */}
        setAuthState(null);
        location.hash = "#/auth";
    } else if (action === "open-search") {
        // Lien « Recherche » dans la topbar -> écran de recherche vide.
        e.preventDefault();
        location.hash = "#/search";
    }
});

// ============================================================
// Routeur (hash-based)
// ============================================================

function parseHash() {
    const raw = location.hash.slice(1) || "/home";
    const [path, qstr] = raw.split("?");
    const params = Object.fromEntries(new URLSearchParams(qstr || ""));
    return { path, params };
}

async function route() {
    hideBanner();
    const { path, params } = parseHash();

    // Route publique : l'écran d'auth (pas de topbar).
    if (path === "/auth") return showAuth();

    // Toutes les autres routes affichent la topbar.
    $("#topbar").hidden = false;

    // Routes publiques (consultation) : on les autorise pour visiteur.
    const isPublic =
        path === "/" ||
        path === "/home" ||
        path.startsWith("/anime/") ||
        path.startsWith("/u/") ||
        path === "/search";

    if (!currentUser && !isPublic) {
        location.hash = "#/auth";
        return;
    }

    if (path === "/" || path === "/home") return showHome();
    if (path.startsWith("/anime/")) {
        const malId = parseInt(path.slice("/anime/".length), 10);
        if (Number.isFinite(malId)) return showAnime(malId);
    }
    if (path === "/me/watchlist") return showWatchlist();
    if (path === "/me") return showProfile(currentUser?.username);
    if (path.startsWith("/u/")) return showProfile(decodeURIComponent(path.slice(3)));
    if (path === "/search") {
        return showSearch(params.q ?? "", parseInt(params.page ?? "1", 10));
    }

    // Fallback
    location.hash = "#/home";
}

window.addEventListener("hashchange", route);

// ============================================================
// Constructeurs de sous-templates
// ============================================================

function makeAnimeCard(a, extraMeta = "") {
    const node = clone("card-anime");
    bind(node, {
        imageUrl: a.imageUrl,
        title: a.title,
        score: a.score != null ? a.score.toFixed(2) + " ★" : "",
        "meta-extra": extraMeta,
    });
    $(".card", node).addEventListener("click", () => {
        location.hash = `#/anime/${a.malId}`;
    });
    return node;
}

function makeTopRow(a, rank) {
    const node = clone("row-top");
    bind(node, {
        rank: "N° " + String(rank).padStart(2, "0"),
        title: a.title,
        score: a.score != null ? a.score.toFixed(2) : "—",
    });
    $("tr", node).addEventListener("click", () => {
        location.hash = `#/anime/${a.malId}`;
    });
    return node;
}

function makeReviewCard(r) {
    const node = clone("card-review");
    bind(node, {
        username: r.username,
        rating: r.rating + "/10",
        createdAt: r.createdAt?.slice(0, 10) ?? "",
        comment: r.comment,
        likes: r.likes,
    });
    const like = $(".like", node);
    if (r.likedByMe) like.classList.add("liked");
    like.addEventListener("click", async () => {
        try {
            if (like.classList.contains("liked")) {
                await reviews.unlike(r.id);
                r.likedByMe = false;
                r.likes--;
            } else {
                await reviews.like(r.id);
                r.likedByMe = true;
                r.likes++;
            }
            like.classList.toggle("liked");
            $("[data-bind='likes']", node).textContent = r.likes;
        } catch (err) {
            handleError(err);
        }
    });

    // Bouton modifier / supprimer si l'utilisateur est l'auteur.
    const isOwner = currentUser && currentUser.id === r.userId;
    for (const el of node.querySelectorAll("[data-owner-only]")) {
        el.hidden = !isOwner;
    }
    if (isOwner) {
        $("[data-action='delete-review']", node).addEventListener("click", async () => {
            if (!confirm("Supprimer cet avis ?")) return;
            try {
                await reviews.remove(r.id);
                showToast("Avis supprimé.");
                route(); // recharge l'écran
            } catch (err) {
                handleError(err);
            }
        });
        $("[data-action='edit-review']", node).addEventListener("click", () => {
            const newRating = parseInt(prompt("Nouvelle note (1-10) :", r.rating), 10);
            if (!Number.isFinite(newRating)) return;
            const newComment = prompt("Nouveau commentaire :", r.comment);
            if (newComment == null) return;
            reviews.update(r.id, newRating, newComment)
                .then(() => { showToast("Avis mis à jour."); route(); })
                .catch(handleError);
        });
    }
    return node;
}

function makeGenreBadge(name) {
    const node = clone("badge-genre");
    bind(node, { name });
    return node;
}

// ============================================================
// Écran 1 — Auth (login / register)
// ============================================================

function showAuth() {
    setAuthState(null);
    $("#topbar").hidden = true;       // pas de nav sur l'écran d'auth
    render("screen-auth");
    let mode = "login";

    const tabs = $$(".auth-tabs button");
    const form = $(".auth-form");
    const onlyRegister = $('[data-only="register"]');
    const usernameInput = $("#auth-username");

    function applyMode(m) {
        mode = m;
        tabs.forEach(b => b.classList.toggle("active", b.dataset.mode === m));
        onlyRegister.hidden = m !== "register";
        usernameInput.required = m === "register";
    }
    tabs.forEach(b => b.addEventListener("click", () => applyMode(b.dataset.mode)));

    form.addEventListener("submit", async (e) => {
        e.preventDefault();
        const fd = new FormData(form);
        try {
            const user = mode === "login"
                ? await auth.login(fd.get("email"), fd.get("password"))
                : await auth.register(
                    fd.get("username"), fd.get("email"), fd.get("password"));
            setAuthState(user);
            location.hash = "#/home";
        } catch (err) {
            handleError(err);
        }
    });
}

// ============================================================
// Écran 2 — Accueil
// ============================================================

async function showHome() {
    render("screen-home");

    // 3 appels parallèles. Chacun a son propre catch -> un panneau
    // qui rate ne casse pas les autres.
    const [discovery, seasonal, top] = await Promise.all([
        anime.discovery().catch(() => null),
        anime.seasonal().catch(() => []),
        anime.top(1).catch(() => []),
    ]);

    // --- Hero : discovery ---
    if (discovery) {
        const hero = $('[data-section="discovery"]');
        bind(hero, {
            imageUrl: discovery.imageUrl,
            title: discovery.title,
            score: discovery.score?.toFixed(2) ?? "—",
            episodes: discovery.episodes ?? "—",
            studio: discovery.studio ?? "",
        });
        $('[data-action="open-anime"]', hero).onclick = (e) => {
            e.preventDefault();
            location.hash = `#/anime/${discovery.malId}`;
        };
    }

    // --- Cette saison ---
    const seasonalList = $('[data-list="seasonal"]');
    seasonal.slice(0, 12).forEach(a => seasonalList.appendChild(makeAnimeCard(a)));

    // --- Top mondial ---
    const topList = $('[data-list="top"]');
    top.slice(0, 25).forEach((a, i) => topList.appendChild(makeTopRow(a, i + 1)));
}

// ============================================================
// Écran 3 — Détail d'un animé
// ============================================================

async function showAnime(malId) {
    render("screen-anime");

    let a, rs;
    try {
        [a, rs] = await Promise.all([
            anime.byId(malId),
            reviews.forAnime(malId, 1).catch(() => []),
        ]);
    } catch (err) {
        handleError(err);
        return;
    }
    if (!a) return;

    bind($("#app"), {
        imageUrl: a.imageUrl,
        malIdLabel: "MAL #" + a.malId,
        title: a.title,
        season: a.season ? a.season.replace("_", " ") : "—",
        episodes: a.episodes ?? "—",
        studio: a.studio ?? "",
        score: a.score?.toFixed(2) ?? "—",
        synopsis: a.synopsis ?? "(Pas de synopsis disponible.)",
        reviewCount: rs.length,
    });

    // Genres
    const genresEl = $('[data-list="genres"]');
    if (a.genres?.length) {
        a.genres.forEach(g => genresEl.appendChild(makeGenreBadge(g)));
    }

    // --- Section watchlist (seulement si connecté) ---
    if (currentUser) {
        let currentEntry = null;
        try {
            const list = await watchlist.list(null, 1, 100);
            currentEntry = list.find(e => e.malId === malId) ?? null;
        } catch { /* on continue sans état initial */ }

        const tabsBox = $('[data-bind="watchlist-tabs"]');
        const removeBtn = $('[data-action="watchlist-remove"]');

        function refreshTabUI(status) {
            for (const tab of tabsBox.querySelectorAll(".tab")) {
                tab.classList.toggle("active", tab.dataset.status === status);
            }
            removeBtn.hidden = !status;
        }
        refreshTabUI(currentEntry?.status);

        for (const tab of tabsBox.querySelectorAll(".tab")) {
            tab.addEventListener("click", async () => {
                try {
                    await watchlist.upsert(malId, tab.dataset.status);
                    refreshTabUI(tab.dataset.status);
                    showToast("Watchlist mise à jour.");
                } catch (err) { handleError(err); }
            });
        }
        removeBtn.addEventListener("click", async () => {
            try {
                await watchlist.remove(malId);
                refreshTabUI(null);
                showToast("Animé retiré.");
            } catch (err) { handleError(err); }
        });
    }

    // --- Liste des avis ---
    const reviewsList = $('[data-list="reviews"]');
    rs.forEach(r => reviewsList.appendChild(makeReviewCard(r)));

    // --- Formulaire de publication d'avis ---
    if (currentUser) {
        const form = $(".review-form");
        form?.addEventListener("submit", async (e) => {
            e.preventDefault();
            const fd = new FormData(form);
            try {
                await reviews.create(
                    malId,
                    parseInt(fd.get("rating"), 10),
                    fd.get("comment"));
                showToast("Avis publié !");
                showAnime(malId); // recharge
            } catch (err) { handleError(err); }
        });
    }
}

// ============================================================
// Écran 4 — Watchlist personnelle
// ============================================================

async function showWatchlist() {
    render("screen-watchlist");

    let currentStatus = STATUS.WATCHING;

    async function load() {
        try {
            const [stat, list] = await Promise.all([
                stats.me(),
                watchlist.list(currentStatus, 1, 100),
            ]);
            // Compteurs
            $('[data-count="PLAN_TO_WATCH"]').textContent = stat.planToWatch;
            $('[data-count="WATCHING"]').textContent = stat.watching;
            $('[data-count="COMPLETED"]').textContent = stat.completed;
            $('[data-count="DROPPED"]').textContent = stat.dropped;

            // Grille
            const grid = $('[data-list="entries"]');
            grid.innerHTML = "";
            for (const e of list) {
                grid.appendChild(makeAnimeCard(
                    { malId: e.malId, title: e.animeTitle, imageUrl: e.animeImageUrl, score: null },
                    STATUS_LABEL[e.status],
                ));
            }
            $('[data-bind="empty"]').hidden = list.length > 0;
        } catch (err) {
            handleError(err);
        }
    }

    // Activer les onglets
    for (const tab of $$(".tabs .tab")) {
        tab.addEventListener("click", () => {
            currentStatus = tab.dataset.status;
            for (const t of $$(".tabs .tab")) {
                t.classList.toggle("active", t === tab);
            }
            load();
        });
    }
    await load();
}

// ============================================================
// Écran 5 — Profil / statistiques
// ============================================================

async function showProfile(username) {
    render("screen-profile");
    if (!username) return;
    try {
        const isMe = currentUser?.username === username;
        const s = isMe ? await stats.me() : await stats.byUsername(username);
        bind($("#app"), {
            username: s.username,
            planToWatch: s.planToWatch,
            watching: s.watching,
            completed: s.completed,
            dropped: s.dropped,
            reviewCount: s.reviewCount,
            averageRating: s.averageRating
                ? s.averageRating.toFixed(2)
                : "—",
        });
    } catch (err) {
        handleError(err);
    }
}

// ============================================================
// Écran 6 — Recherche
// ============================================================

async function showSearch(q, page) {
    render("screen-search");

    // Pré-remplit le champ avec la requête courante.
    const input = $("#search-q");
    input.value = q;
    $('[data-bind="query-label"]').textContent = q ? `« ${q} »` : "";

    $(".search-form").addEventListener("submit", (e) => {
        e.preventDefault();
        const v = input.value.trim();
        if (!v) return;
        location.hash = `#/search?q=${encodeURIComponent(v)}&page=1`;
    });

    if (!q) return;

    let results = [];
    try {
        results = await anime.search(q, page);
    } catch (err) {
        handleError(err);
        return;
    }

    const grid = $('[data-list="results"]');
    results.forEach(a => grid.appendChild(makeAnimeCard(a)));

    // Pagination très simple : afficher « page suivante » s'il y a
    // une page entière de résultats (25), « précédente » si page > 1.
    if (page > 1) {
        const prev = $('[data-action="prev-page"]');
        prev.hidden = false;
        prev.onclick = () => {
            location.hash = `#/search?q=${encodeURIComponent(q)}&page=${page - 1}`;
        };
    }
    if (results.length >= 25) {
        const next = $('[data-action="next-page"]');
        next.hidden = false;
        next.onclick = () => {
            location.hash = `#/search?q=${encodeURIComponent(q)}&page=${page + 1}`;
        };
    }
}

// ============================================================
// Bootstrap : on regarde si une session existe déjà au chargement.
// ============================================================

(async function bootstrap() {
    try {
        const user = await auth.current();
        setAuthState(user);
    } catch (err) {
        handleError(err);
    }
    route();
})();
