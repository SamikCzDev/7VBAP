import { session } from './session.js';
import { esc, reportError } from './ui.js';
import { renderVenues } from './views/venues.js';
import { renderVenueDetail } from './views/venue-detail.js';
import { renderReservations } from './views/reservations.js';
import { renderAdmin } from './views/admin.js';
import { renderLogin } from './views/login.js';

// Jednoduchý router nad location.hash. Funkce redirect vrací cestu, na kterou se má
// přesměrovat, pokud pohled není pro aktuálního uživatele dostupný.
const routes = [
    { pattern: /^\/$/, render: renderVenues },
    { pattern: /^\/venues\/(\d+)$/, render: renderVenueDetail },
    { pattern: /^\/reservations$/, render: renderReservations, redirect: () => (session.isLoggedIn ? null : '/login') },
    { pattern: /^\/admin$/, render: renderAdmin, redirect: () => (session.isAdmin ? null : '/login') },
    { pattern: /^\/login$/, render: renderLogin, redirect: () => (session.isLoggedIn ? '/' : null) },
];

const app = document.getElementById('app');
const nav = document.getElementById('nav');

function currentPath() {
    return location.hash.slice(1) || '/';
}

async function renderRoute() {
    renderNav();
    const path = currentPath();
    for (const route of routes) {
        const match = path.match(route.pattern);
        if (!match) {
            continue;
        }
        const redirect = route.redirect?.();
        if (redirect) {
            location.hash = `#${redirect}`;
            return;
        }
        app.replaceChildren();
        try {
            await route.render(app, ...match.slice(1));
        } catch (error) {
            reportError(error);
            app.innerHTML = `<div class="card empty">${esc(error.message)}</div>`;
        }
        return;
    }
    app.innerHTML = '<div class="card empty">Stránka nenalezena.</div>';
}

function renderNav() {
    const path = currentPath();
    const link = (href, label) =>
        `<a href="#${href}" class="${path === href ? 'active' : ''}">${label}</a>`;
    nav.innerHTML = `
        ${link('/', 'Sportoviště')}
        ${session.isLoggedIn ? link('/reservations', 'Moje rezervace') : ''}
        ${session.isAdmin ? link('/admin', 'Administrace') : ''}
        <span class="spacer"></span>
        ${session.isLoggedIn
            ? `<span class="user">${esc(session.user.fullName)}</span>
               <button class="link" id="logout">Odhlásit</button>`
            : link('/login', 'Přihlásit se')}`;
    nav.querySelector('#logout')?.addEventListener('click', () => {
        session.end();
        location.hash = '#/';
    });
}

window.addEventListener('hashchange', renderRoute);
session.onChange(renderRoute);
renderRoute();
