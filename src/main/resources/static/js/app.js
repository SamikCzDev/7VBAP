import { session } from './session.js';
import { esc, reportError } from './ui.js';
import { renderVenues } from './views/venues.js';
import { renderVenueDetail } from './views/venue-detail.js';
import { renderReservations } from './views/reservations.js';
import { renderAdmin } from './views/admin.js';
import { renderLogin } from './views/login.js';

// A simple router on top of location.hash. The redirect function returns the path to go to
// when the view is not available to the current user.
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
    app.innerHTML = '<div class="card empty">Page not found.</div>';
}

function renderNav() {
    const path = currentPath();
    const link = (href, label) =>
        `<a href="#${href}" class="${path === href ? 'active' : ''}">${label}</a>`;
    nav.innerHTML = `
        ${link('/', 'Venues')}
        ${session.isLoggedIn ? link('/reservations', 'My reservations') : ''}
        ${session.isAdmin ? link('/admin', 'Administration') : ''}
        <span class="spacer"></span>
        ${session.isLoggedIn
            ? `<span class="user">${esc(session.user.fullName)}</span>
               <button class="link" id="logout">Log out</button>`
            : link('/login', 'Log in')}`;
    nav.querySelector('#logout')?.addEventListener('click', () => {
        session.end();
        location.hash = '#/';
    });
}

window.addEventListener('hashchange', renderRoute);
session.onChange(renderRoute);
renderRoute();
